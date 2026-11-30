package org.opennomad.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Download por HTTP(S) que continua de onde parou (cabeçalho Range). */
class HttpDownloader : Downloader {

    override suspend fun download(url: String, target: File, onProgress: (Long, Long) -> Unit) {
        withContext(Dispatchers.IO) {
            target.parentFile?.mkdirs()
            val existing = if (target.exists()) target.length() else 0L
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 15_000
                connection.readTimeout = 30_000
                if (existing > 0) connection.setRequestProperty("Range", "bytes=$existing-")
                connection.connect()

                val code = connection.responseCode
                val length = connection.contentLengthLong
                val append = code == HttpURLConnection.HTTP_PARTIAL
                if (code == 416) {
                    // Servidor diz que o arquivo já estava completo.
                    onProgress(existing, existing)
                } else if (code == HttpURLConnection.HTTP_OK || append) {
                    val startAt = if (append) existing else 0L
                    val total = if (length >= 0) startAt + length else -1L
                    var done = startAt
                    var lastReport = 0L
                    connection.inputStream.use { input ->
                        FileOutputStream(target, append).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                ensureActive()
                                val n = input.read(buffer)
                                if (n < 0) break
                                output.write(buffer, 0, n)
                                done += n
                                val now = System.nanoTime()
                                if (now - lastReport > 250_000_000L) {
                                    lastReport = now
                                    onProgress(done, total)
                                }
                            }
                        }
                    }
                    onProgress(done, if (total >= 0) total else done)
                } else {
                    throw IOException("HTTP $code")
                }
            } finally {
                connection.disconnect()
            }
        }
    }
}
