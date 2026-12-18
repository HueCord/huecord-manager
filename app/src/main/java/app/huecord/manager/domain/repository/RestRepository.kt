package app.huecord.manager.domain.repository

import app.huecord.manager.network.service.RestService

class RestRepository(private val service: RestService) {

    suspend fun getLatestRelease(repo: String, assets: List<String>) = service.getLatestRelease(repo, assets)

    suspend fun getMirrorTag(repo: String) = service.getMirrorTag(repo)

    suspend fun getCommits(repo: String, page: Int = 1, perPage: Int = 30) = service.getCommits(repo, page, perPage)
}
