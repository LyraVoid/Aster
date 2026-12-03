package me.bmax.apatch

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

class I18nStringsTest {
    private val res = File("src/main/res")

    private fun strings(dir: File, translatableOnly: Boolean = false): Map<String, String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(dir, "strings.xml"))
        val nodes = document.getElementsByTagName("string")
        return buildMap {
            for (i in 0 until nodes.length) {
                val element = nodes.item(i) as Element
                if (!translatableOnly || element.getAttribute("translatable") != "false") {
                    put(element.getAttribute("name"), element.textContent)
                }
            }
        }
    }

    private fun locales(): List<File> =
        res.listFiles { file -> file.isDirectory && file.name.startsWith("values-") && File(file, "strings.xml").exists() }
            .orEmpty()
            .sortedBy { it.name }

    @Test
    fun everyLocaleCarriesEveryTranslatableString() {
        val base = strings(File(res, "values"))
        val translatable = strings(File(res, "values"), translatableOnly = true).keys
        val missing = locales().associate { locale ->
            locale.name to translatable.filterNot { it in strings(locale).keys }
        }.filterValues { it.isNotEmpty() }
        assertEquals(emptySet<String>(), missing.keys)
    }

    @Test
    fun placeholdersAndEscapesSurviveTranslation() {
        val base = strings(File(res, "values"))
        val placeholder = Regex("%(?:\\d+\\$)?[a-zA-Z%]")
        val problems = mutableListOf<String>()
        for (locale in locales()) {
            for ((name, text) in strings(locale)) {
                val source = base[name] ?: continue
                if (placeholder.findAll(text).map { it.value }.toList().sorted() !=
                    placeholder.findAll(source).map { it.value }.toList().sorted()
                ) {
                    problems += "${locale.name}:$name"
                }
                if (text.isBlank() && source.isNotBlank()) problems += "${locale.name}:$name is blank"
            }
        }
        assertTrue(problems.toString(), problems.isEmpty())
    }
}
