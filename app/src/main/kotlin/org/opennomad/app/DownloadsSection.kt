package org.opennomad.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.opennomad.core.DownloadError
import org.opennomad.core.DownloadStatus
import org.opennomad.core.DownloadsUiState
import org.opennomad.core.ModuleUiState

/**
 * TELA DE TESTE dos downloads. Só observa o estado e chama ações. Sem lógica.
 */
@Composable
fun DownloadsSection(
    state: DownloadsUiState,
    onStart: (String) -> Unit,
    onPause: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Downloads", style = MaterialTheme.typography.titleLarge)
        Text("Espaço livre: " + formatBytes(state.freeBytes))
        Text("Usado pelos módulos: " + formatBytes(state.usedBytes))
        state.modules.forEach { module ->
            ModuleRow(module, onStart, onPause, onDelete)
        }
    }
}

@Composable
private fun ModuleRow(
    module: ModuleUiState,
    onStart: (String) -> Unit,
    onPause: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(module.name, style = MaterialTheme.typography.titleMedium)
        Text(module.description)
        Text("Tamanho: " + formatBytes(module.totalBytes))

        when (module.status) {
            DownloadStatus.NOT_INSTALLED -> {
                if (module.downloadedBytes > 0) {
                    LinearProgressIndicator(progress = module.progress, modifier = Modifier.fillMaxWidth())
                    Text("Pausado: " + formatBytes(module.downloadedBytes) + " de " + formatBytes(module.totalBytes))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onStart(module.id) }) {
                        Text(if (module.downloadedBytes > 0) "Continuar" else "Baixar")
                    }
                    if (module.downloadedBytes > 0) {
                        OutlinedButton(onClick = { onDelete(module.id) }) { Text("Descartar") }
                    }
                }
            }
            DownloadStatus.DOWNLOADING -> {
                LinearProgressIndicator(progress = module.progress, modifier = Modifier.fillMaxWidth())
                Text(formatBytes(module.downloadedBytes) + " de " + formatBytes(module.totalBytes))
                OutlinedButton(onClick = { onPause(module.id) }) { Text("Pausar") }
            }
            DownloadStatus.INSTALLED -> {
                Text("Instalado")
                OutlinedButton(onClick = { onDelete(module.id) }) { Text("Apagar") }
            }
            DownloadStatus.FAILED -> {
                Text(errorText(module.error))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onStart(module.id) }) { Text("Tentar de novo") }
                    if (module.downloadedBytes > 0) {
                        OutlinedButton(onClick = { onDelete(module.id) }) { Text("Descartar") }
                    }
                }
            }
        }
    }
}

private fun errorText(error: DownloadError?): String = when (error) {
    DownloadError.NOT_ENOUGH_SPACE -> "Sem espaço suficiente no aparelho."
    DownloadError.NETWORK -> "Falha de rede. O que já foi baixado foi guardado."
    DownloadError.CORRUPTED -> "Arquivo corrompido. Foi apagado, baixe de novo."
    null -> "Erro desconhecido."
}

private fun formatBytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) String.format("%.1f GB", mb / 1024) else String.format("%.1f MB", mb)
}
