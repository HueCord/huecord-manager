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
        val temps = urls.indices.map { out.resolveSibling("${out.name}.$it.tmp") }
        temps.forEach { it.delete() }
        val dead = mutableSetOf<Int>()
        var reason = "Nenhum endereço para baixar"

        try {
            for (round in 0..retryDelays.size) {
                if (round > 0) delay(retryDelays[round - 1])
                for ((index, url) in urls.withIndex()) {
                    if (index in dead) continue
                    val temp = temps[index]
                    when (val result = attempt(url, temp, onProgressUpdate)) {
                        Attempt.Done -> {
                            if (!validate(temp)) {
                                temp.delete()
                                reason = "O arquivo baixado de $url está corrompido"
                                continue
                            }
                            out.delete()
                            if (!temp.renameTo(out)) {
                                temp.copyTo(out, overwrite = true)
                                temp.delete()
                            }
                            return@withContext DownloadResult.Success(url)
                        }

                        is Attempt.Retry -> reason = result.reason

                        is Attempt.Give -> {
                            reason = result.reason
                            dead += index
                            temp.delete()
                        }
                    }
                }
                if (dead.size == urls.size) break
            }
        } catch (e: CancellationException) {
            temps.forEach { it.delete() }
            if (!currentCoroutineContext().isActive) return@withContext DownloadResult.Cancelled
            throw e
        }

        temps.forEach { it.delete() }
        DownloadResult.Error(reason)
    }

    suspend fun downloadUpdate(url: String, out: File, onProgressUpdate: (Float?) -> Unit) =
        download(listOf(url), out, onProgressUpdate = onProgressUpdate)

    private sealed interface Attempt {
        data object Done : Attempt
        data class Retry(val reason: String) : Attempt
        data class Give(val reason: String) : Attempt
    }

    private suspend fun attempt(url: String, temp: File, onProgressUpdate: (Float?) -> Unit): Attempt {
        val offset = if (temp.exists()) temp.length() else 0L
        return try {
            httpClient.prepareGet(url) {
                if (offset > 0) header(HttpHeaders.Range, "bytes=$offset-")
            }.execute { response ->
                val status = response.status
                if (status == HttpStatusCode.RequestedRangeNotSatisfiable) {
                    temp.delete()
                    return@execute Attempt.Retry("O servidor recusou a retomada de $url")
                }
                if (!status.isSuccess()) {
                    val reason = "Erro HTTP ${status.value} em $url"
                    val permanent = status.value in 400..499 && status.value != 408 && status.value != 429
                    return@execute if (permanent) Attempt.Give(reason) else Attempt.Retry(reason)
                }

                val resumed = offset > 0 && status == HttpStatusCode.PartialContent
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
                    total != null && copied != total -> Attempt.Retry(
                        "Download incompleto de $url: $copied de $total bytes",
                    )

                    copied == 0L -> Attempt.Retry("O arquivo baixado de $url está vazio")

                    else -> Attempt.Done
                }
            }
        } catch (_: TimeoutCancellationException) {
            Attempt.Retry("A conexão parou de responder ao baixar $url")
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Attempt.Retry("Falha de rede em $url: ${e.message ?: e::class.simpleName}")
        } catch (e: Exception) {
            Attempt.Retry("Falha ao baixar $url: ${e.message ?: e::class.simpleName}")
        }
    }

    private companion object {
        const val BUFFER_SIZE = 256 * 1024
        const val STALL_MILLIS = 30_000L
        val RETRY_DELAYS = listOf(1_000L, 2_000L, 4_000L)
    }
}

sealed interface DownloadResult {
    data class Success(val source: String) : DownloadResult
    data object Cancelled : DownloadResult
    data class Error(val debugReason: String) : DownloadResult
}
