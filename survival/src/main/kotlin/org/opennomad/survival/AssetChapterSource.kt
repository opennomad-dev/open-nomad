package org.opennomad.survival

import android.content.Context

/** Lê os capítulos (.md) da pasta assets/survival do app, na ordem do nome do arquivo. */
class AssetChapterSource(
    private val context: Context,
    private val directory: String = "survival"
) : ChapterSource {

    override fun chapters(): List<Chapter> {
        val assets = context.assets
        val names = (assets.list(directory) ?: emptyArray())
            .filter { it.endsWith(".md") }
            .sorted()
        return names.map { name ->
            val text = assets.open("$directory/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }
            ChapterParser.fromMarkdown(name.removeSuffix(".md"), text)
        }
    }
}
