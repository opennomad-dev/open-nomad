package org.opennomad.survival

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Veja [SurvivalUiState] para o manual de uso na interface. */
class SurvivalViewModel(
    private val source: ChapterSource,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private var chapters: List<Chapter> = emptyList()
    private val _state = MutableStateFlow(SurvivalUiState())
    val state: StateFlow<SurvivalUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = try {
                withContext(ioDispatcher) { source.chapters() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
            chapters = loaded
            _state.update {
                it.copy(
                    isLoading = false,
                    chapters = loaded.map { c -> ChapterSummary(c.id, c.number, c.title) }
                )
            }
        }
    }

    fun onQueryChange(query: String) {
        val results = if (query.isBlank()) emptyList() else SearchEngine.search(chapters, query)
        _state.update { it.copy(query = query, results = results) }
    }

    fun openChapter(id: String) {
        val chapter = chapters.firstOrNull { it.id == id } ?: return
        val reader = ReaderState(chapter.id, chapter.number, chapter.title, MarkdownParser.parse(chapter.body))
        _state.update { it.copy(reader = reader) }
    }

    fun closeChapter() {
        _state.update { it.copy(reader = null) }
    }

    fun toggleCheck(blockId: Int) {
        _state.update { s ->
            val reader = s.reader ?: return@update s
            val key = reader.chapterId + "#" + blockId
            val items = if (s.checkedItems.contains(key)) s.checkedItems - key else s.checkedItems + key
            s.copy(checkedItems = items)
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val app = context.applicationContext
            return viewModelFactory {
                initializer { SurvivalViewModel(AssetChapterSource(app)) }
            }
        }
    }
}
