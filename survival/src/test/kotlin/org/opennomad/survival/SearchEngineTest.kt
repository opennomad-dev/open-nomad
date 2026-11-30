package org.opennomad.survival

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchEngineTest {

    private val agua = ChapterParser.fromMarkdown(
        "01-agua",
        "# 01 — Água\n\n## Purificação\n\nFerva a água por pelo menos 1 minuto antes de beber.\n\n## Armazenamento\n\nGuarde em recipiente limpo."
    )
    private val fogo = ChapterParser.fromMarkdown(
        "02-fogo",
        "# 02 — Fogo\n\n## Como acender\n\nUse isca seca e gravetos finos. Mantenha água por perto."
    )
    private val all = listOf(agua, fogo)

    @Test fun ignoresAccentsAndCase() {
        val results = SearchEngine.search(all, "AGUA")
        assertTrue(results.any { it.chapterId == "01-agua" })
    }

    @Test fun allWordsMustAppearInTheSameSection() {
        val results = SearchEngine.search(all, "ferva minuto")
        assertEquals(1, results.size)
        assertEquals("Purificação", results[0].sectionTitle)
    }

    @Test fun noMatchReturnsEmpty() {
        assertTrue(SearchEngine.search(all, "foguete").isEmpty())
    }

    @Test fun blankQueryReturnsEmpty() {
        assertTrue(SearchEngine.search(all, "   ").isEmpty())
    }

    @Test fun chapterAboutTheTermComesFirst() {
        val results = SearchEngine.search(all, "agua")
        assertEquals("01-agua", results.first().chapterId)
    }

    @Test fun snippetContainsTheMatch() {
        val result = SearchEngine.search(all, "gravetos").single()
        assertTrue(result.snippet.contains("gravetos"))
        assertEquals("02-fogo", result.chapterId)
    }
}
