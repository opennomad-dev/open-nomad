package org.opennomad.survival

/** Trecho de texto. [bold] = true quando estava entre ** no Markdown. */
data class Span(val text: String, val bold: Boolean = false)

/** Pedaços do capítulo, já prontos para a tela desenhar. */
sealed interface Block {
    /** level: 1, 2 ou 3 (títulos mais fundos viram 3). */
    data class Heading(val level: Int, val spans: List<Span>) : Block
    data class Paragraph(val spans: List<Span>) : Block
    data class Bullet(val spans: List<Span>) : Block
    data class Numbered(val number: Int, val spans: List<Span>) : Block
    /** id = posição do bloco no capítulo. Usado para marcar/desmarcar. */
    data class Checkbox(val id: Int, val spans: List<Span>) : Block
    data class Quote(val spans: List<Span>) : Block
    data class Table(val header: List<List<Span>>, val rows: List<List<List<Span>>>) : Block
}

/** Texto puro do bloco, sem formatação. Usado na busca. */
fun Block.plainText(): String = when (this) {
    is Block.Heading -> spans.plain()
    is Block.Paragraph -> spans.plain()
    is Block.Bullet -> spans.plain()
    is Block.Numbered -> spans.plain()
    is Block.Checkbox -> spans.plain()
    is Block.Quote -> spans.plain()
    is Block.Table -> (listOf(header) + rows).joinToString(" ") { row -> row.joinToString(" ") { it.plain() } }
}

fun List<Span>.plain(): String = joinToString("") { it.text }

/** Lê o subconjunto de Markdown usado no guia: títulos, listas, negrito, citação, tabela e checklist. */
object MarkdownParser {

    private val HEADING = Regex("^(#{1,6})\\s+(.*)$")
    private val CHECKBOX = Regex("^[-*]\\s+\\[([ xX])]\\s+(.*)$")
    private val BULLET = Regex("^[-*]\\s+(.*)$")
    private val NUMBERED = Regex("^(\\d+)[.)]\\s+(.*)$")
    private val QUOTE = Regex("^>\\s?(.*)$")
    private val RULE = Regex("^(-{3,}|\\*{3,}|_{3,})$")
    private val TABLE_SEPARATOR = Regex("^:?-+:?$")
    private val LINK = Regex("\\[([^\\]]*)]\\(([^)]*)\\)")

    fun parse(markdown: String): List<Block> {
        val lines = markdown.replace("\r\n", "\n").split("\n")
        val blocks = mutableListOf<Block>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.isEmpty() || RULE.matches(line)) {
                i++
            } else if (line.startsWith("|")) {
                val tableLines = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith("|")) {
                    tableLines.add(lines[i].trim())
                    i++
                }
                blocks.add(parseTable(tableLines))
            } else {
                val block = parseLine(line, blocks.size)
                if (block != null) blocks.add(block)
                i++
            }
        }
        return blocks
    }

    private fun parseLine(line: String, id: Int): Block? {
        HEADING.matchEntire(line)?.let {
            return Block.Heading(minOf(it.groupValues[1].length, 3), parseInline(it.groupValues[2]))
        }
        CHECKBOX.matchEntire(line)?.let {
            return Block.Checkbox(id, parseInline(it.groupValues[2]))
        }
        BULLET.matchEntire(line)?.let {
            return Block.Bullet(parseInline(it.groupValues[1]))
        }
        NUMBERED.matchEntire(line)?.let {
            return Block.Numbered(it.groupValues[1].toInt(), parseInline(it.groupValues[2]))
        }
        QUOTE.matchEntire(line)?.let {
            val content = it.groupValues[1].trim()
            return if (content.isEmpty()) null else Block.Quote(parseInline(content))
        }
        return Block.Paragraph(parseInline(line))
    }

    private fun parseTable(lines: List<String>): Block.Table {
        val rows = lines.map { line -> line.trim().trim('|').split("|").map { it.trim() } }
        val header = rows.first()
        val body = rows.drop(1).filterNot { row -> row.all { TABLE_SEPARATOR.matches(it) } }
        return Block.Table(
            header = header.map { parseInline(it) },
            rows = body.map { row -> row.map { parseInline(it) } }
        )
    }

    /** Converte **negrito** em spans e troca [texto](link) por "texto". */
    fun parseInline(raw: String): List<Span> {
        val text = LINK.replace(raw) { it.groupValues[1] }
        val spans = mutableListOf<Span>()
        val current = StringBuilder()
        var bold = false
        var i = 0
        while (i < text.length) {
            if (text.startsWith("**", i)) {
                if (current.isNotEmpty()) {
                    spans.add(Span(current.toString(), bold))
                    current.setLength(0)
                }
                bold = !bold
                i += 2
            } else {
                current.append(text[i])
                i++
            }
        }
        if (current.isNotEmpty()) spans.add(Span(current.toString(), bold))
        return spans
    }
}
