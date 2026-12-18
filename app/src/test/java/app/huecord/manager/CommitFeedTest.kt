package app.huecord.manager

import app.huecord.manager.network.service.HttpService
import app.huecord.manager.network.service.RestService
import app.huecord.manager.network.utils.ApiResponse
import app.huecord.manager.network.utils.CommitCache
import app.huecord.manager.network.utils.parseAtom
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class CommitFeedTest {

    private val feed = """
        <?xml version="1.0" encoding="UTF-8"?>
        <feed xmlns="http://www.w3.org/2005/Atom" xmlns:media="http://search.yahoo.com/mrss/">
          <title>Recent Commits to huecord:main</title>
          <entry>
            <id>tag:github.com,2008:Grit::Commit/1d67151d91b109aa2a1f3aa7b2b57489d449a0a0</id>
            <link type="text/html" rel="alternate" href="https://github.com/HueCord/huecord/commit/1d67151d91b109aa2a1f3aa7b2b57489d449a0a0"/>
            <title>
                fix: temas padrão ligam todos os pacotes e atualizam a lista antes de…
            </title>
            <updated>2026-12-18T16:11:53Z</updated>
            <media:thumbnail height="30" width="30" url="https://avatars.githubusercontent.com/u/244047666?s=30&amp;v=4"/>
            <author>
              <name>DarkModeBR</name>
              <uri>https://github.com/DarkModeBR</uri>
            </author>
            <content type="html">
              &lt;pre style=&#39;white-space:pre-wrap;width:81ex&#39;&gt;fix: temas &amp;amp; pacotes ligados antes de baixar&lt;/pre&gt;
            </content>
          </entry>
          <entry>
            <id>tag:github.com,2008:Grit::Commit/99c67766442ce8b08e5303c944fccd0097057b4c</id>
            <link type="text/html" rel="alternate" href="https://github.com/HueCord/huecord/commit/99c67766442ce8b08e5303c944fccd0097057b4c"/>
            <title>feat: API</title>
            <updated>2026-12-18T15:46:24Z</updated>
            <author>
              <name>DarkModeBR</name>
            </author>
            <content type="html">&lt;pre&gt;feat: API&lt;/pre&gt;</content>
          </entry>
        </feed>
    """.trimIndent()

    private fun service(
        handler:
        suspend io.ktor.client.engine.mock.MockRequestHandleScope.(
            io.ktor.client.request.HttpRequestData,
        ) -> io.ktor.client.request.HttpResponseData,
    ) = RestService(HttpService(Json { ignoreUnknownKeys = true }, HttpClient(MockEngine(handler))))

    @Test
    fun parsesAtomEntries() {
        val commits = parseAtom(feed)
        assertEquals(
            listOf("1d67151d91b109aa2a1f3aa7b2b57489d449a0a0", "99c67766442ce8b08e5303c944fccd0097057b4c"),
            commits.map { it.sha },
        )
        val first = commits.first()
        assertEquals("fix: temas & pacotes ligados antes de baixar", first.info.message)
        assertEquals("https://github.com/HueCord/huecord/commit/1d67151d91b109aa2a1f3aa7b2b57489d449a0a0", first.url)
        assertEquals("DarkModeBR", first.author?.username)
        assertEquals("https://avatars.githubusercontent.com/u/244047666?s=30&v=4", first.author?.avatar)
        assertEquals("2026-12-18T16:11:53Z", first.info.committer.date.toString())
        assertEquals("https://github.com/ghost.png", commits[1].author?.avatar)
    }

    @Test
    fun firstPageIsOneWithPageSize() = runBlocking {
        var query = ""
        service { request ->
            query = request.url.encodedQuery
            respond("[]", HttpStatusCode.OK, io.ktor.http.headersOf("Content-Type", "application/json"))
        }.getCommits("HueCord/huecord", 1, 30)
        assertEquals("page=1&per_page=30", query)
    }

    @Test
    fun rateLimitedApiFallsBackToAtomFeed() = runBlocking {
        val result = service { request ->
            if (request.url.host == "api.github.com") respondError(HttpStatusCode.Forbidden) else respond(feed)
        }.getCommits("HueCord/huecord", 1, 30)
        assertTrue(result is ApiResponse.Success)
        assertEquals(2, (result as ApiResponse.Success).data.size)
    }

    @Test
    fun cacheRoundTrip() {
        val cache = CommitCache(Files.createTempDirectory("c").toFile().resolve("commits.json"), Json)
        assertEquals(emptyList<Any>(), cache.load())
        val commits = parseAtom(feed)
        cache.save(commits)
        assertEquals(commits, cache.load())
    }
}
