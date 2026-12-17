package app.huecord.manager.domain.repository

import app.huecord.manager.network.service.RestService

class RestRepository(private val service: RestService) {

    suspend fun getLatestRelease(repo: String, assets: List<String>) = service.getLatestRelease(repo, assets)

    suspend fun getCommits(repo: String, page: Int = 1) = service.getCommits(repo, page)
}
