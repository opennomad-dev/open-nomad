package org.opennomad.survival

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChapterParserTest {

    @Test fun numberAndTitleAreSplit() {
        val c = ChapterParser.fromMarkdown("00-comece-aqui", "# 00 — Comece aqui\n\nTexto")
        assertEquals("00", c.number)
        assertEquals("Comece aqui", c.title)
        assertEquals("00-comece-aqui", c.id)
    }

    @Test fun titleWithoutNumber() {
        val c = ChapterParser.fromMarkdown("README", "# Manual de Sobrevivência\n\nTexto")
        assertNull(c.number)
        assertEquals("Manual de Sobrevivência", c.title)
    }

    @Test fun fileWithoutTitleFallsBackToId() {
        val c = ChapterParser.fromMarkdown("sem-titulo", "só texto")
        assertEquals("sem-titulo", c.title)
    }

    @Test fun byteOrderMarkAndWindowsLineEndingsAreHandled() {
        val c = ChapterParser.fromMarkdown("x", "\uFEFF# 01 — Água\r\n\r\nTexto")
        assertEquals("01", c.number)
        assertEquals("Água", c.title)
    }
}
