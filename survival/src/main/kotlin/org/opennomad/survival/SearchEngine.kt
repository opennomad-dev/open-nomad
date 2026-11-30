package org.opennomad.survival

import java.text.Normalizer

/** Um trecho encontrado pela busca. [sectionTitle] é a seção (## ...) dentro do capítulo. */
data class SearchResult(
    val chapterId: String,
    val chapterTitle: String,
    val sectionTitle: String?,
    val snippet: String
)

private class Section(val title: String?, val text: String)

private class Scored(val score: Int, val result: SearchResult)

/** Busca por palavras, sem diferenciar maiúsculas nem acentos. Todas as palavras precisam aparecer. */
object SearchEngine {

    private val MARKS = Regex("\\p{M}+")
    private val SPACES = Regex("\\s+")

    fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(MARKS, "")

    fun search(chapters: List<Chapter>, query: String, limit: Int = 30): List<SearchResult> {
        val terms = normalize(query).split(SPACES).filter { it.isNotEmpty() }
        if (terms.isEmpty()) return emptyList()

        val scored = ArrayList<Scored>()
        for (chapter in chapters) {
            val chapterTitleN = normalize(chapter.title)
            for (section in sections(chapter)) {
                val titleN = normalize(section.title ?: "")
                val textN = normalize(section.text)
                val haystack = "$chapterTitleN $titleN $textN"
                if (!terms.all { haystack.contains(it) }) continue

                var score = 0
                for (term in terms) {
                    score += countOccurrences(textN, term)
                    if (titleN.contains(term)) score += 5
                    if (chapterTitleN.contains(term)) score += 3
                }
                scored.add(
                    Scored(
                        score,
                        SearchResult(chapter.id, chapter.title, section.title, snippet(section, textN, terms))
                    )
                )
            }
        }
        return scored.sortedByDescending { it.score }.take(limit).map { it.result }
    }

    private fun sections(chapter: Chapter): List<Section> {
        val result = mutableListOf<Section>()
        var title: String? = null
        val text = StringBuilder()
        for (block in MarkdownParser.parse(chapter.body)) {
            if (block is Block.Heading) {
                if (title != null || text.isNotEmpty()) result.add(Section(title, text.toString().trim()))
                text.setLength(0)
                title = block.plainText()
            } else {
                text.append(block.plainText()).append(' ')
            }
        }
        if (title != null || text.isNotEmpty()) result.add(Section(title, text.toString().trim()))
        return result
    }

    private fun countOccurrences(text: String, term: String): Int {
        var count = 0
        var index = text.indexOf(term)
        while (index >= 0) {
            count++
            index = text.indexOf(term, index + term.length)
        }
        return count
    }

    private fun snippet(section: Section, normalizedText: String, terms: List<String>): String {
        val text = section.text
        if (text.isEmpty()) return section.title ?: ""
        val first = terms.map { normalizedText.indexOf(it) }.filter { it >= 0 }.minOrNull()
        if (first == null || normalizedText.length != text.length) return text.take(160)
        val start = (first - 40).coerceAtLeast(0)
        val end = (first + 120).coerceAtMost(text.length)
        return (if (start > 0) "…" else "") +
            text.substring(start, end).trim() +
            (if (end < text.length) "…" else "")
    }
}
