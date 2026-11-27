package com.example.peak_poe_pt2

import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Multi-language safety net (Part 3). Runs on every CI build via testDebugUnitTest.
 *
 * Fails if a string added in English is missing from the isiZulu or isiXhosa file, if a
 * translation drops or changes a placeholder such as %1$d (which would crash or show the
 * wrong value at runtime), or if a translation is left empty.
 */
class StringsCompletenessTest {

    private val languages = mapOf("isiZulu" to "values-zu", "isiXhosa" to "values-xh")

    // Gradle runs unit tests from the app module folder; Android Studio may use the project root
    private fun resFile(folder: String): File =
        listOf("src/main/res/$folder/strings.xml", "app/src/main/res/$folder/strings.xml")
            .map { File(it) }
            .firstOrNull { it.exists() }
            ?: error("Cannot find $folder/strings.xml (working dir: ${File(".").absolutePath})")

    /** key -> text for every translatable <string> and <plurals> item. */
    private fun load(folder: String): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(resFile(folder))
        val result = linkedMapOf<String, String>()

        val strings = doc.getElementsByTagName("string")
        for (i in 0 until strings.length) {
            val e = strings.item(i) as Element
            if (e.getAttribute("translatable") == "false") continue
            result[e.getAttribute("name")] = e.textContent
        }
        val plurals = doc.getElementsByTagName("plurals")
        for (i in 0 until plurals.length) {
            val p = plurals.item(i) as Element
            val items = p.getElementsByTagName("item")
            for (j in 0 until items.length) {
                val item = items.item(j) as Element
                result[p.getAttribute("name") + "#" + item.getAttribute("quantity")] = item.textContent
            }
        }
        return result
    }

    private fun placeholders(text: String): List<String> =
        Regex("""%(\d+\$)?[sd]""").findAll(text).map { it.value }.sorted().toList()

    @Test
    fun everyEnglishString_isTranslated() {
        val english = load("values")
        for ((language, folder) in languages) {
            val missing = english.keys - load(folder).keys
            assertTrue("$language is missing: $missing", missing.isEmpty())
        }
    }

    @Test
    fun translations_haveNoUnknownKeys() {
        val english = load("values")
        for ((language, folder) in languages) {
            val extra = load(folder).keys - english.keys
            assertTrue("$language has keys not in English: $extra", extra.isEmpty())
        }
    }

    @Test
    fun translations_keepTheSamePlaceholders() {
        val english = load("values")
        for ((language, folder) in languages) {
            for ((key, text) in load(folder)) {
                val expected = placeholders(english[key] ?: continue)
                assertTrue(
                    "$language '$key' has placeholders ${placeholders(text)}, expected $expected",
                    placeholders(text) == expected
                )
            }
        }
    }

    @Test
    fun translations_areNotEmpty() {
        for ((language, folder) in languages) {
            val empty = load(folder).filterValues { it.isBlank() }.keys
            assertTrue("$language has empty strings: $empty", empty.isEmpty())
        }
    }
}
