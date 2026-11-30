package org.opennomad.core

import android.content.Context
import android.os.StatFs
import java.io.File

/**
 * Guarda os módulos na pasta própria do app (não precisa de permissão).
 * Atenção: ao desinstalar o app, os módulos baixados são apagados junto.
 */
class AndroidStorageSource(context: Context) : StorageSource {

    override val modulesDir: File = File(
        context.getExternalFilesDir(null) ?: context.filesDir,
        "modules"
    ).apply { mkdirs() }

    override fun freeBytes(): Long = StatFs(modulesDir.path).availableBytes
}
