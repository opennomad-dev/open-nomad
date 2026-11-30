package org.opennomad.core

import java.io.File

/** Um módulo que o usuário pode baixar (mapa, Wikipedia, modelo de IA...). */
data class ModuleInfo(
    val id: String,
    val name: String,
    val description: String,
    val url: String,
    /** Tamanho esperado em bytes. Usado para checar espaço livre antes de baixar. */
    val sizeBytes: Long,
    /** Nome do arquivo salvo no aparelho. */
    val fileName: String,
    /** SHA-256 em hexadecimal. Se informado, o arquivo é verificado ao terminar. */
    val sha256: String? = null
)

/** Onde os módulos ficam guardados e quanto espaço sobra (nos testes usamos uma versão falsa). */
interface StorageSource {
    val modulesDir: File
    fun freeBytes(): Long
}

/** Baixa um arquivo (nos testes usamos uma versão falsa). */
interface Downloader {
    /**
     * Baixa [url] para [target]. Se [target] já existir, continua de onde parou.
     * Chama [onProgress] com (bytes baixados, tamanho total ou -1 se desconhecido).
     * Lança exceção em caso de erro e respeita o cancelamento da coroutine.
     */
    suspend fun download(url: String, target: File, onProgress: (Long, Long) -> Unit)
}
