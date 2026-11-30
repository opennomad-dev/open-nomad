package org.opennomad.survival

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test fun headingLevels() {
        val blocks = MarkdownParser.parse("# Um\n## Dois\n### Três\n#### Quatro")
        assertEquals(listOf(1, 2, 3, 3), blocks.map { (it as Block.Heading).level })
        assertEquals("Um", (blocks[0] as Block.Heading).spans.plain())
    }

    @Test fun boldBecomesSpans() {
        val spans = MarkdownParser.parseInline("Ligue **192** agora")
        assertEquals(
            listOf(Span("Ligue ", false), Span("192", true), Span(" agora", false)),
            spans
        )
    }

    @Test fun linkKeepsOnlyText() {
        val spans = MarkdownParser.parseInline("Veja [Água](01-agua.md) depois")
        assertEquals("Veja Água depois", spans.plain())
    }

    @Test fun listsAndParagraphs() {
        val blocks = MarkdownParser.parse("Texto solto\n\n- item a\n* item b\n1. passo um\n2. passo dois")
        assertTrue(blocks[0] is Block.Paragraph)
        assertTrue(blocks[1] is Block.Bullet)
        assertTrue(blocks[2] is Block.Bullet)
        assertEquals(1, (blocks[3] as Block.Numbered).number)
        assertEquals(2, (blocks[4] as Block.Numbered).number)
        assertEquals(5, blocks.size)
    }

    @Test fun checkboxKeepsBlockPosition() {
        val blocks = MarkdownParser.parse("# Lista\n- [ ] Lanterna\n- [x] Água")
        val first = blocks[1] as Block.Checkbox
        val second = blocks[2] as Block.Checkbox
        assertEquals(1, first.id)
        assertEquals(2, second.id)
        assertEquals("Lanterna", first.spans.plain())
    }

    @Test fun quoteIsReadAndEmptyQuoteIsIgnored() {
        val blocks = MarkdownParser.parse("> **Aviso:** cuidado\n>\n")
        assertEquals(1, blocks.size)
        val quote = blocks[0] as Block.Quote
        assertEquals("Aviso: cuidado", quote.spans.plain())
        assertTrue(quote.spans[0].bold)
    }

    @Test fun tableSkipsSeparatorRow() {
        val md = "| Serviço | Número |\n|---|---:|\n| SAMU | **192** |\n| Bombeiros | **193** |"
        val table = MarkdownParser.parse(md).single() as Block.Table
        assertEquals(listOf("Serviço", "Número"), table.header.map { it.plain() })
        assertEquals(2, table.rows.size)
        assertEquals("SAMU", table.rows[0][0].plain())
        assertEquals("193", table.rows[1][1].plain())
    }

    @Test fun blankLinesAndRulesAreSkipped() {
        val blocks = MarkdownParser.parse("\n\n---\n\nOlá\n")
        assertEquals(1, blocks.size)
    }
}
