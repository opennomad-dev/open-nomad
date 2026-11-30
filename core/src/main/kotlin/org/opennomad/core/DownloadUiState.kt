package org.opennomad.core

enum class DownloadStatus { NOT_INSTALLED, DOWNLOADING, INSTALLED, FAILED }

enum class DownloadError { NOT_ENOUGH_SPACE, NETWORK, CORRUPTED }

/** Estado de um módulo na lista de downloads. */
data class ModuleUiState(
    val id: String,
    val name: String,
    val description: String,
    val totalBytes: Long,
    val status: DownloadStatus,
    val downloadedBytes: Long,
    val error: DownloadError? = null
) {
    /** Progresso de 0f a 1f. */
    val progress: Float
        get() = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
}

/**
 * MANUAL DA INTERFACE: gerenciador de downloads.
 *
 * Como usar na tela:
 *   val vm: DownloadViewModel = viewModel(factory = DownloadViewModel.factory(context, DefaultCatalog.modules))
 *   val state by vm.state.collectAsStateWithLifecycle()
 *
 * Campos de DownloadsUiState:
 * - modules: lista de módulos, na ordem do catálogo.
 * - freeBytes: espaço livre no aparelho.
 * - usedBytes: espaço que os módulos ocupam (inclui downloads pela metade).
 *
 * Campos de cada ModuleUiState:
 * - status: NOT_INSTALLED (botão "Baixar", ou "Continuar" se downloadedBytes > 0),
 *           DOWNLOADING (botão "Pausar"), INSTALLED (botão "Apagar"),
 *           FAILED (mostre o erro e deixe tentar de novo).
 * - progress: 0f..1f para a barra de progresso. downloadedBytes e totalBytes para o texto.
 * - error: NOT_ENOUGH_SPACE (sem espaço), NETWORK (falha de rede, o download pode ser
 *          continuado) ou CORRUPTED (arquivo corrompido, foi apagado; baixa de novo).
 *
 * Ações no DownloadViewModel:
 * - start(id): inicia ou continua o download.
 * - pause(id): pausa. O que já foi baixado fica guardado.
 * - delete(id): apaga o módulo e qualquer download pela metade.
 *
 * Limitação atual: o download só segue enquanto o app está aberto. Ao fechar, o que foi
 * baixado fica guardado e pode ser continuado. Serviço em segundo plano virá depois.
 */
data class DownloadsUiState(
    val modules: List<ModuleUiState> = emptyList(),
    val freeBytes: Long = 0L,
    val usedBytes: Long = 0L
)
