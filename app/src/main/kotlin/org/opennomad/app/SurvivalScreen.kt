package org.opennomad.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import org.opennomad.survival.Block
import org.opennomad.survival.ChapterSummary
import org.opennomad.survival.ReaderState
import org.opennomad.survival.SearchResult
import org.opennomad.survival.Span
import org.opennomad.survival.SurvivalUiState

/**
 * TELA DE TESTE do guia de sobrevivência. Só observa o estado e chama ações. Sem lógica.
 */
@Composable
fun SurvivalScreen(
    state: SurvivalUiState,
    onQueryChange: (String) -> Unit,
    onOpenChapter: (String) -> Unit,
    onCloseChapter: () -> Unit,
    onToggleCheck: (Int) -> Unit,
    onExit: () -> Unit
) {
    val reader = state.reader
    BackHandler { if (reader != null) onCloseChapter() else onExit() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (reader != null) {
            ReaderContent(state, reader, onCloseChapter, onToggleCheck)
        } else {
            ListContent(state, onQueryChange, onOpenChapter, onExit)
        }
    }
}

@Composable
private fun ListContent(
    state: SurvivalUiState,
    onQueryChange: (String) -> Unit,
    onOpenChapter: (String) -> Unit,
    onExit: () -> Unit
) {
    TextButton(onClick = onExit) { Text("← Voltar") }
    Text("Guia de sobrevivência", style = MaterialTheme.typography.headlineMedium)
    Text("Material educativo. Não substitui treinamento, avaliação médica nem as orientações das autoridades.")
    OutlinedTextField(
        value = state.query,
        onValueChange = onQueryChange,
        label = { Text("Buscar") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    if (state.isLoading) {
        Text("Carregando...")
    } else if (state.query.isNotBlank()) {
        if (state.results.isEmpty()) {
            Text("Nada encontrado.")
        }
        state.results.forEach { result -> ResultRow(result, onOpenChapter) }
    } else {
        state.chapters.forEach { chapter -> ChapterRow(chapter, onOpenChapter) }
    }
}

@Composable
private fun ChapterRow(chapter: ChapterSummary, onOpen: (String) -> Unit) {
    val label = if (chapter.number != null) chapter.number + " — " + chapter.title else chapter.title
    Text(
        text = label,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(chapter.id) }
            .padding(vertical = 12.dp)
    )
}

@Composable
private fun ResultRow(result: SearchResult, onOpen: (String) -> Unit) {
    val heading = if (result.sectionTitle != null) {
        result.chapterTitle + " › " + result.sectionTitle
    } else {
        result.chapterTitle
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(result.chapterId) }
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(heading, style = MaterialTheme.typography.titleSmall)
        Text(result.snippet)
    }
}

@Composable
private fun ReaderContent(
    state: SurvivalUiState,
    reader: ReaderState,
    onClose: () -> Unit,
    onToggleCheck: (Int) -> Unit
) {
    TextButton(onClick = onClose) { Text("← Capítulos") }
    reader.blocks.forEach { block -> BlockView(block, state, onToggleCheck) }
}

@Composable
private fun BlockView(block: Block, state: SurvivalUiState, onToggleCheck: (Int) -> Unit) {
    when (block) {
        is Block.Heading -> Text(
            text = styled(block.spans),
            style = when (block.level) {
                1 -> MaterialTheme.typography.headlineSmall
                2 -> MaterialTheme.typography.titleLarge
                else -> MaterialTheme.typography.titleMedium
            },
            modifier = Modifier.padding(top = 8.dp)
        )
        is Block.Paragraph -> Text(styled(block.spans))
        is Block.Bullet -> Text(
            text = styled(listOf(Span("•  ")) + block.spans),
            modifier = Modifier.padding(start = 8.dp)
        )
        is Block.Numbered -> Text(
            text = styled(listOf(Span(block.number.toString() + ".  ")) + block.spans),
            modifier = Modifier.padding(start = 8.dp)
        )
        is Block.Checkbox -> Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = state.isChecked(block.id),
                onCheckedChange = { onToggleCheck(block.id) }
            )
            Text(styled(block.spans))
        }
        is Block.Quote -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(12.dp)
        ) {
            Text(styled(block.spans))
        }
        is Block.Table -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TableRow(block.header.map { cell -> cell.map { it.copy(bold = true) } })
            block.rows.forEach { row -> TableRow(row) }
        }
    }
}

@Composable
private fun TableRow(cells: List<List<Span>>) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        cells.forEach { cell -> Text(text = styled(cell), modifier = Modifier.weight(1f)) }
    }
}

private fun styled(spans: List<Span>): AnnotatedString = buildAnnotatedString {
    spans.forEach { span ->
        if (span.bold) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(span.text) }
        } else {
            append(span.text)
        }
    }
}
