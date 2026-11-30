package org.opennomad.survival

/** Um capítulo do guia. [body] é o Markdown completo. */
data class Chapter(
    val id: String,
    /** Número do capítulo ("00", "01"...) ou null se o título não tiver. */
    val number: String?,
    val title: String,
    val body: String
)

/** De onde vêm os capítulos (nos testes usamos uma versão falsa). */
interface ChapterSource {
    fun chapters(): List<Chapter>
}

object ChapterParser {

    private val TITLE = Regex("^#\\s+(?:(\\d+)\\s*[—–-]\\s*)?(.+)$")

    /** O título vem da primeira linha: "# 00 — Comece aqui" vira número "00" e título "Comece aqui". */
    fun fromMarkdown(id: String, raw: String): Chapter {
        val text = raw.removePrefix("\uFEFF").replace("\r\n", "\n")
        val firstLine = text.lineSequence().firstOrNull { it.isNotBlank() }?.trim() ?: ""
        val match = TITLE.matchEntire(firstLine)
        val number = match?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }
        val title = match?.groupValues?.get(2)?.trim()?.takeIf { it.isNotEmpty() } ?: id
        return Chapter(id = id, number = number, title = title, body = text)
    }
}
