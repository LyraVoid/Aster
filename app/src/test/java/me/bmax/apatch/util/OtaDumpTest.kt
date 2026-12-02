package me.bmax.apatch.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream

class OtaDumpTest {
    @Test
    fun reportsProgressAndKeepsTheLastError() {
        val progress = mutableListOf<Float?>()
        val logs = mutableListOf<String>()
        val error = OtaDump.drain(
            ByteArrayInputStream(
                (
                    "[+] Fetching manifest (0%)\r[+] Fetching manifest (50%)\r" +
                        "[+] Fetching manifest (100%)\n[E] payload missing\n"
                    ).toByteArray(),
            ),
            onLog = { logs += it },
            onProgress = { value, _ -> progress += value },
        )

        assertEquals(listOf(0f, 0.5f, 1f), progress.filterNotNull())
        assertEquals("[E] payload missing", error)
        assertEquals(true, logs.any { it.contains("100%") })
    }

    @Test
    fun returnsNullWhenTheToolOnlyPrintsProgress() {
        val error = OtaDump.drain(
            ByteArrayInputStream("[+] Extracting (100%)\n".toByteArray()),
            onLog = {},
            onProgress = { _, _ -> },
        )

        assertNull(error)
    }
}
