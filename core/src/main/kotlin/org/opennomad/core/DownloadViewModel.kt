package org.opennomad.core

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Veja [DownloadsUiState] para o manual de uso na interface. */
class DownloadViewModel(
    private val catalog: List<ModuleInfo>,
    private val downloader: Downloader,
    private val storage: StorageSource,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val safetyMarginBytes: Long = DEFAULT_SAFETY_MARGIN_BYTES
) : ViewModel() {

    private val store = ModuleStore(storage.modulesDir)
    private val jobs = HashMap<String, Job>()
    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<DownloadsUiState> = _state.asStateFlow()

    fun start(id: String) {
        val module = catalog.firstOrNull { it.id == id } ?: return
        if (jobs[id]?.isActive == true || store.isInstalled(module)) return

        val missing = module.sizeBytes - store.partialBytes(module)
        if (missing > storage.freeBytes() - safetyMarginBytes) {
            update(id) { it.copy(status = DownloadStatus.FAILED, error = DownloadError.NOT_ENOUGH_SPACE) }
            return
        }

        update(id) { it.copy(status = DownloadStatus.DOWNLOADING, error = null) }
        jobs[id] = viewModelScope.launch {
            try {
                downloader.download(module.url, store.partFile(module)) { done, total ->
                    update(id) {
                        it.copy(
                            downloadedBytes = done,
                            totalBytes = if (total > 0) total else it.totalBytes
                        )
                    }
                }
                val valid = withContext(ioDispatcher) {
                    val expected = module.sha256
                    if (expected != null && !store.sha256(store.partFile(module)).equals(expected, ignoreCase = true)) {
                        store.deletePartial(module)
                        false
                    } else {
                        store.finish(module)
                        true
                    }
                }
                if (valid) {
                    update(id) {
                        it.copy(status = DownloadStatus.INSTALLED, downloadedBytes = it.totalBytes, error = null)
                    }
                } else {
                    update(id) {
                        it.copy(
                            status = DownloadStatus.FAILED,
                            downloadedBytes = 0L,
                            error = DownloadError.CORRUPTED
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                update(id) { it.copy(status = DownloadStatus.FAILED, error = DownloadError.NETWORK) }
            } finally {
                refreshSpace()
            }
        }
    }

    /** Pausa o download. O que já foi baixado fica guardado para continuar depois. */
    fun pause(id: String) {
        jobs.remove(id)?.cancel()
        update(id) {
            if (it.status == DownloadStatus.DOWNLOADING) it.copy(status = DownloadStatus.NOT_INSTALLED) else it
        }
        refreshSpace()
    }

    /** Apaga o módulo e qualquer download pela metade. */
    fun delete(id: String) {
        val module = catalog.firstOrNull { it.id == id } ?: return
        jobs.remove(id)?.cancel()
        store.deleteAll(module)
        update(id) {
            it.copy(status = DownloadStatus.NOT_INSTALLED, downloadedBytes = 0L, error = null)
        }
        refreshSpace()
    }

    private fun update(id: String, change: (ModuleUiState) -> ModuleUiState) {
        _state.update { s ->
            s.copy(modules = s.modules.map { if (it.id == id) change(it) else it })
        }
    }

    private fun refreshSpace() {
        _state.update { it.copy(freeBytes = storage.freeBytes(), usedBytes = store.usedBytes(catalog)) }
    }

    private fun initialState(): DownloadsUiState = DownloadsUiState(
        modules = catalog.map { m ->
            val installed = store.isInstalled(m)
            ModuleUiState(
                id = m.id,
                name = m.name,
                description = m.description,
                totalBytes = m.sizeBytes,
                status = if (installed) DownloadStatus.INSTALLED else DownloadStatus.NOT_INSTALLED,
                downloadedBytes = if (installed) m.sizeBytes else store.partialBytes(m)
            )
        },
        freeBytes = storage.freeBytes(),
        usedBytes = store.usedBytes(catalog)
    )

    companion object {
        /** Espaço que sempre deixamos livre no aparelho: 50 MB. */
        const val DEFAULT_SAFETY_MARGIN_BYTES = 50L * 1024 * 1024

        fun factory(context: Context, catalog: List<ModuleInfo>): ViewModelProvider.Factory {
            val app = context.applicationContext
            return viewModelFactory {
                initializer { DownloadViewModel(catalog, HttpDownloader(), AndroidStorageSource(app)) }
            }
        }
    }
}
