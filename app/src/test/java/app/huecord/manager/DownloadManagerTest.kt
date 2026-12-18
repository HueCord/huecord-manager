package app.huecord.manager

import app.huecord.manager.domain.manager.DownloadManager
import app.huecord.manager.domain.manager.DownloadResult
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.writer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DownloadManagerTest {

    private val content = ByteArray(1000) { it.toByte() }

    private fun out(): File = Files.createTempDirectory("dl").toFile().resolve("file.bin")

    private fun manager(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        DownloadManager(HttpClient(MockEngine(handler)), stallMillis = 200, retryDelays = listOf(0, 0, 0))

    private fun MockRequestHandleScope.full(bytes: ByteArray = content) = respond(
        bytes,
        HttpStatusCode.OK,
        headersOf(HttpHeaders.ContentLength, bytes.size.toString()),
    )

    @Test
    fun downloadsWholeFile() = runBlocking {
        val file = out()
        val result = manager { full() }.download(listOf("https://a/f"), file)
        assertTrue(result is DownloadResult.Success)
        assertArrayEquals(content, file.readBytes())
    }

    @Test
    fun shortDownloadIsAnError() = runBlocking {
        val file = out()
        val result = manager {
            respond(
                content.copyOf(995),
                HttpStatusCode.OK,
                headersOf(HttpHeaders.ContentLength, content.size.toString()),
            )
        }.download(listOf("https://a/f"), file)
        assertTrue(result is DownloadResult.Error)
        assertFalse(file.exists())
    }

    @Test
    fun stalledConnectionIsRetried() = runBlocking {
        var calls = 0
        val file = out()
        val result = manager {
            calls++
            if (calls == 1) {
                respond(
                    CoroutineScope(Dispatchers.IO).writer { awaitCancellation() }.channel,
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentLength, content.size.toString()),
                )
            } else {
                full()
            }
        }.download(listOf("https://a/f"), file)
        assertTrue(result is DownloadResult.Success)
        assertEquals(2, calls)
    }

    @Test
    fun fallsBackToNextSource() = runBlocking {
        val file = out()
        val result = manager { request ->
            if (request.url.host == "a") respondError(HttpStatusCode.ServiceUnavailable) else full()
        }.download(listOf("https://a/f", "https://b/f"), file)
        assertTrue(result is DownloadResult.Success)
        assertArrayEquals(content, file.readBytes())
    }

    @Test
    fun resumesWithRange() = runBlocking {
        var calls = 0
        val ranges = mutableListOf<String?>()
        val file = out()
        val result = manager { request ->
            calls++
            ranges += request.headers[HttpHeaders.Range]
            if (calls == 1) {
                respond(
                    CoroutineScope(Dispatchers.IO).writer {
                        channel.writeFully(content, 0, 400)
                        channel.flush()
                        awaitCancellation()
                    }.channel,
                    HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentLength, content.size.toString()),
                )
            } else {
                val start = request.headers[HttpHeaders.Range]!!.removePrefix("bytes=").removeSuffix("-").toInt()
                respond(
                    ByteReadChannel(content.copyOfRange(start, content.size)),
                    HttpStatusCode.PartialContent,
                    headersOf(
                        HttpHeaders.ContentLength to listOf((content.size - start).toString()),
                        HttpHeaders.ContentRange to listOf("bytes $start-${content.size - 1}/${content.size}"),
                    ),
                )
            }
        }.download(listOf("https://a/f"), file)
        assertTrue(result is DownloadResult.Success)
        assertEquals(listOf(null, "bytes=400-"), ranges)
        assertArrayEquals(content, file.readBytes())
    }

    @Test
    fun rejectedFileIsNotKept() = runBlocking {
        val file = out()
        val result = manager { full() }.download(listOf("https://a/f"), file, validate = { false })
        assertTrue(result is DownloadResult.Error)
        assertFalse(file.exists())
    }

    @Test
    fun alternatesSourcesInsteadOfInsistingOnOne() = runBlocking {
        val hosts = mutableListOf<String>()
        val file = out()
        val result = manager { request ->
            hosts += request.url.host
            if (request.url.host == "a") respondError(HttpStatusCode.ServiceUnavailable) else full()
        }.download(listOf("https://a/f", "https://b/f"), file)
        assertEquals(DownloadResult.Success("https://b/f"), result)
        assertEquals(listOf("a", "b"), hosts)
    }

    @Test
    fun notFoundIsNotRetried() = runBlocking {
        val hosts = mutableListOf<String>()
        val result = manager { request ->
            hosts += request.url.host
            if (request.url.host ==
                "a"
            ) {
                respondError(HttpStatusCode.NotFound)
            } else {
                respondError(HttpStatusCode.ServiceUnavailable)
            }
        }.download(listOf("https://a/f", "https://b/f"), out())
        assertTrue(result is DownloadResult.Error)
        assertEquals(1, hosts.count { it == "a" })
        assertEquals(4, hosts.count { it == "b" })
    }
}
