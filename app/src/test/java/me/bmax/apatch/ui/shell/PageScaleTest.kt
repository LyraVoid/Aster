package me.bmax.apatch.ui.shell

import org.junit.Assert.assertEquals
import org.junit.Test

class PageScaleTest {
    @Test
    fun convertsExistingDpiRelativeToTheDeviceDensity() {
        assertEquals(1f, pageScaleFromDensity(-1, 480), 0f)
        assertEquals(0.9f, pageScaleFromDensity(432, 480), 0.001f)
        assertEquals(0.8f, pageScaleFromDensity(320, 480), 0f)
        assertEquals(1.1f, pageScaleFromDensity(720, 480), 0f)
    }
}
