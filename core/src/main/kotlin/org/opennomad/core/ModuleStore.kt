package org.opennomad.core

import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** Cuida dos arquivos dos módulos no disco. Download pela metade fica como "nome.part". */
class ModuleStore(private val dir: File) {

    init { dir.mkdirs() }

    fun finalFile(m: ModuleInfo) = File(dir, m.fileName)

    fun partFile(m: ModuleInfo) = File(dir, m.fileName + ".part")

    fun isInstalled(m: ModuleInfo) = finalFile(m).isFile

    fun partialBytes(m: ModuleInfo): Long = partFile(m).let { if (it.isFile) it.length() else 0L }

    fun usedBytes(catalog: List<ModuleInfo>): Long = catalog.sumOf { m ->
        (if (isInstalled(m)) finalFile(m).length() else 0L) + partialBytes(m)
    }

    fun deletePartial(m: ModuleInfo) {
        partFile(m).delete()
    }

    fun deleteAll(m: ModuleInfo) {
        finalFile(m).delete()
        partFile(m).delete()
    }

    /** Transforma o arquivo ".part" no arquivo final. */
    fun finish(m: ModuleInfo) {
        val target = finalFile(m)
        if (target.exists()) target.delete()
        if (!partFile(m).renameTo(target)) throw IOException("Não foi possível salvar ${m.fileName}")
    }

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
