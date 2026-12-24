package app.huecord.manager

import app.huecord.manager.domain.manager.Language
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class LanguageTest {
    private val english = strings("values")
    private val translations = listOf("values-pt", "values-es").associateWith(::strings)

    private fun elements(path: String, tag: String): List<Element> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/$path"))
        val nodes = document.getElementsByTagName(tag)
        return List(nodes.length) { nodes.item(it) as Element }
    }

    private fun strings(folder: String) = elements("$folder/strings.xml", "string")
        .filter { it.getAttribute("translatable") != "false" }
        .associate { it.getAttribute("name") to it.textContent }

    private fun placeholders(text: String) = Regex("""%\d\$[sd]""").findAll(text).map { it.value }.sorted().toList()

    @Test
    fun everyLanguageHasEveryText() = translations.forEach { (folder, texts) ->
        assertEquals(folder, english.keys, texts.keys)
        assertTrue(folder, texts.values.none { it.isBlank() })
    }

    @Test
    fun placeholdersMatch() = translations.forEach { (folder, texts) ->
        english.forEach { (name, text) ->
            assertEquals("$folder/$name", placeholders(text), placeholders(texts.getValue(name)))
        }
    }

    @Test
    fun systemSettingsOfferTheSameLanguages() = assertEquals(
        Language.entries.mapNotNull { it.tag },
        elements("xml/locales_config.xml", "locale").map { it.getAttribute("android:name") },
    )

    @Test
    fun readsTheLanguageChosenInAndroid() {
        assertEquals(Language.SYSTEM, Language.of(""))
        assertEquals(Language.PORTUGUESE, Language.of("pt-BR"))
        assertEquals(Language.ENGLISH, Language.of("en-GB,pt-BR"))
        assertEquals(Language.SPANISH, Language.of("es-MX"))
        assertEquals(Language.SYSTEM, Language.of("fr-FR"))
    }
}
