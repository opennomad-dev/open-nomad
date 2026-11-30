package org.opennomad.core

/**
 * Lista de módulos disponíveis para baixar.
 * Por enquanto só há um arquivo de teste. Mapas, Wikipedia e IA entram nas próximas fases.
 */
object DefaultCatalog {
    val modules: List<ModuleInfo> = listOf(
        ModuleInfo(
            id = "teste-1mb",
            name = "Arquivo de teste (1 MB)",
            description = "Só para testar o gerenciador de downloads. Pode apagar.",
            url = "https://proof.ovh.net/files/1Mb.dat",
            sizeBytes = 1_048_576L,
            fileName = "teste-1mb.dat"
        )
    )
}
