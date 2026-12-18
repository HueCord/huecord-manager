package app.huecord.manager.network.service

import app.huecord.manager.network.dto.Commit
import app.huecord.manager.network.dto.Release
import app.huecord.manager.network.utils.ApiResponse
import app.huecord.manager.network.utils.parseAtom
import app.huecord.manager.network.utils.releaseOf
import app.huecord.manager.network.utils.tagOfReleaseUrl
import app.huecord.manager.utils.mirrorLatest
import app.huecord.manager.utils.tagOfLatestJson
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

    suspend fun getMirrorTag(repo: String): String? = withContext(Dispatchers.IO) {
        when (val response = httpService.request<String> { url(mirrorLatest(repo)) }) {
            is ApiResponse.Success -> tagOfLatestJson(response.data)
            else -> null
        }
    }

    suspend fun getCommits(repo: String, page: Int = 1, perPage: Int = 30): ApiResponse<List<Commit>> =
        withContext(Dispatchers.IO) {
            val api = httpService.request<List<Commit>> {
                url("https://api.github.com/repos/$repo/commits")
                parameter("page", page)
                parameter("per_page", perPage)
            }
            if (api is ApiResponse.Success || page > 1) return@withContext api

            when (val feed = httpService.request<String> { url("https://github.com/$repo/commits/main.atom") }) {
                is ApiResponse.Success -> parseAtom(feed.data).takeIf { it.isNotEmpty() }?.let {
                    ApiResponse.Success(it)
                }
                    ?: api

                else -> api
            }
        }
}
