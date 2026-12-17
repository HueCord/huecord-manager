package app.huecord.manager.network.service

import app.huecord.manager.network.dto.Commit
import app.huecord.manager.network.dto.Release
import app.huecord.manager.network.utils.releaseOf
import app.huecord.manager.network.utils.tagOfReleaseUrl
import io.ktor.client.request.head
import io.ktor.client.request.parameter
import io.ktor.client.request.url
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RestService(private val httpService: HttpService) {

    suspend fun getLatestRelease(repo: String, assets: List<String>): Release? = withContext(Dispatchers.IO) {
        runCatching {
            val response = httpService.http.head("https://github.com/$repo/releases/latest")
            if (!response.status.isSuccess()) return@runCatching null
            tagOfReleaseUrl(response.call.request.url.toString())?.let { releaseOf(repo, it, assets) }
        }.getOrNull()
    }

    suspend fun getCommits(repo: String, page: Int = 1) = withContext(Dispatchers.IO) {
        httpService.request<List<Commit>> {
            url("https://api.github.com/repos/$repo/commits")
            parameter("page", page)
        }
    }
}
