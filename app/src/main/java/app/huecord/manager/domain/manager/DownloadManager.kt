package app.huecord.manager.domain.manager

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class DownloadManager(
    private val httpClient: HttpClient,
    private val stallMillis: Long = STALL_MILLIS,
    private val retryDelays: List<Long> = RETRY_DELAYS,
) {

    suspend fun download(
        urls: List<String>,
        out: File,
        validate: (File) -> Boolean = { true },
        onProgressUpdate: (Float?) -> Unit = {},
    ): DownloadResult = withContext(Dispatchers.IO) {
        onProgressUpdate(null)
        out.parentFile?.mkdirs()
        val temp = out.resolveSibling("${out.name}.tmp")
        val reasons = mutableListOf<String>()

        try {
            for (url in urls) {
                temp.delete()
                for (attempt in 0..retryDelays.size) {
                    if (attempt > 0) delay(retryDelays[attempt - 1])
                    val reason = attempt(url, temp, onProgressUpdate) ?: run {
                        if (!validate(temp)) {
                            temp.delete()
                            "O arquivo baixado de $url está corrompido"
                        } else {
                            out.delete()
                            if (!temp.renameTo(out)) {
                                temp.copyTo(out, overwrite = true)
                                temp.delete()
                            }
                            return@withContext DownloadResult.Success
                        }
                    }
                    reasons += reason
                }
            }
        } catch (e: CancellationException) {
            temp.delete()
            if (!currentCoroutineContext().isActive) return@withContext DownloadResult.Cancelled
            throw e
        }

        temp.delete()
        DownloadResult.Error(reasons.lastOrNull() ?: "Nenhum endereço para baixar")
    }

    suspend fun downloadUpdate(url: String, out: File, onProgressUpdate: (Float?) -> Unit) =
        download(listOf(url), out, onProgressUpdate = onProgressUpdate)

    private suspend fun attempt(url: String, temp: File, onProgressUpdate: (Float?) -> Unit): String? {
        val offset = if (temp.exists()) temp.length() else 0L
        return try {
            httpClient.prepareGet(url) {
                if (offset > 0) header(HttpHeaders.Range, "bytes=$offset-")
            }.execute { response ->
                val resumed = offset > 0 && response.status == HttpStatusCode.PartialContent
                if (!response.status.isSuccess()) return@execute "Erro HTTP ${response.status.value} em $url"

                val start = if (resumed) offset else 0L
                val total = response.contentLength()?.let { it + start }
                val body = response.bodyAsChannel()
                var copied = start

                FileOutputStream(temp, resumed).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = withTimeout(stallMillis) { body.readAvailable(buffer, 0, buffer.size) }
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        copied += read
                        onProgressUpdate(total?.takeIf { it > 0 }?.let { (copied.toFloat() / it).coerceIn(0f, 1f) })
                    }
                }

                when {
                    total != null && copied != total ->
                        "Download incompleto de $url: $copied de $total bytes"

                    copied == 0L -> "O arquivo baixado de $url está vazio"

                    else -> null
                }
            }
        } catch (_: TimeoutCancellationException) {
            "A conexão parou de responder ao baixar $url"
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            "Falha de rede em $url: ${e.message ?: e::class.simpleName}"
        } catch (e: Exception) {
            "Falha ao baixar $url: ${e.message ?: e::class.simpleName}"
        }
    }

    private companion object {
        const val BUFFER_SIZE = 256 * 1024
        const val STALL_MILLIS = 30_000L
        val RETRY_DELAYS = listOf(1_000L, 2_000L, 4_000L)
    }
}

sealed interface DownloadResult {
    data object Success : DownloadResult
    data object Cancelled : DownloadResult
    data class Error(val debugReason: String) : DownloadResult
}
