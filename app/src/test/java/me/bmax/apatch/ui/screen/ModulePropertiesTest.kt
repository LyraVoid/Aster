package me.bmax.apatch.ui.screen

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModulePropertiesTest {
    @Test fun onlyReadsBoundedRootMetadata() {
        val properties = readModuleProperties(zip("module.prop", "id=sample\nname=Example\nversion=v2"))
        assertEquals("sample", properties?.getProperty("id"))
        assertEquals("v2", properties?.getProperty("version"))
        assertNull(readModuleProperties(zip("folder/module.prop", "id=sample")))
        assertNull(readModuleProperties(zip("module.prop", "description=" + "x".repeat(65_536))))
    }

    private fun zip(path: String, text: String) = ByteArrayOutputStream().let { bytes ->
        ZipOutputStream(bytes).use {
            it.putNextEntry(ZipEntry(path))
            it.write(text.toByteArray())
        }
        bytes.toByteArray().inputStream()
    }
}
