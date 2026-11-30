package org.opennomad.survival

/** Item da lista de capítulos. Mostre "number — title" (ou só title se number for null). */
data class ChapterSummary(val id: String, val number: String?, val title: String)

/** Capítulo aberto para leitura. */
data class ReaderState(
    val chapterId: String,
    val number: String?,
    val title: String,
    val blocks: List<Block>
)

/**
 * MANUAL DA INTERFACE: guia de sobrevivência (100% offline, textos Markdown dentro do app).
 *
 * Como usar na tela:
 *   val vm: SurvivalViewModel = viewModel(factory = SurvivalViewModel.factory(context))
 *   val state by vm.state.collectAsStateWithLifecycle()
 *
 * Campos:
 * - isLoading: true até os capítulos serem lidos (mostre "carregando...").
 * - chapters: lista de capítulos, na ordem. Toque chama vm.openChapter(id).
 * - query: texto da busca. Atualize com vm.onQueryChange(texto).
 * - results: resultados da busca (vazio se query está vazia). Toque chama
 *   vm.openChapter(result.chapterId). Se query não está vazia e results está vazio,
 *   mostre "nada encontrado".
 * - reader: se não for null, mostre o capítulo aberto (senão mostre a lista).
 *   reader.blocks é a lista de blocos para desenhar (título, parágrafo, lista, tabela...).
 *   Cada texto vem como lista de Span; Span.bold = true deve ser desenhado em negrito.
 * - checkedItems / isChecked(blockId): caixas marcadas dos checklists (só na memória por enquanto).
 *
 * Ações no SurvivalViewModel: onQueryChange(texto), openChapter(id), closeChapter(),
 * toggleCheck(blockId) (blockId vem de Block.Checkbox.id).
 */
data class SurvivalUiState(
    val isLoading: Boolean = true,
    val chapters: List<ChapterSummary> = emptyList(),
    val query: String = "",
    val results: List<SearchResult> = emptyList(),
    val reader: ReaderState? = null,
    val checkedItems: Set<String> = emptySet()
) {
    fun isChecked(blockId: Int): Boolean =
        reader != null && checkedItems.contains(reader.chapterId + "#" + blockId)
}
