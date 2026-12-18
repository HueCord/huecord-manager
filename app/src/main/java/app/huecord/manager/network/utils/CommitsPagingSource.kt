package app.huecord.manager.network.utils

import androidx.paging.PagingSource
import androidx.paging.PagingState
import app.huecord.manager.BuildConfig
import app.huecord.manager.domain.repository.RestRepository
import app.huecord.manager.network.dto.Commit

const val FORK_POINT = "9ca0d587c8b5a7efce554276d2a213eb84976c29"

fun List<Commit>.untilForkPoint(): Pair<List<Commit>, Boolean> {
    val end = indexOfFirst { it.sha == FORK_POINT }
    return if (end < 0) this to false else take(end) to true
}

class CommitsPagingSource(private val repo: RestRepository, private val cache: CommitCache) :
    PagingSource<Int, Commit>() {

    override fun getRefreshKey(state: PagingState<Int, Commit>): Int? = null

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Commit> {
        val page = params.key ?: FIRST_PAGE
        val perPage = params.loadSize.coerceIn(1, MAX_PAGE_SIZE)

        return when (val response = repo.getCommits(BuildConfig.REPO, page, perPage)) {
            is ApiResponse.Success -> {
                val (commits, reachedFork) = response.data.untilForkPoint()
                if (page == FIRST_PAGE) cache.save(commits)
                LoadResult.Page(
                    data = commits,
                    prevKey = null,
                    nextKey = if (commits.size >= perPage && !reachedFork) page + 1 else null,
                )
            }

            is ApiResponse.Failure -> cachedOr(page, response.error)

            is ApiResponse.Error -> cachedOr(page, response.error)
        }
    }

    private fun cachedOr(page: Int, error: Throwable): LoadResult<Int, Commit> {
        val cached = if (page == FIRST_PAGE) cache.load() else emptyList()
        return if (cached.isEmpty()) LoadResult.Error(error) else LoadResult.Page(cached, null, null)
    }

    private companion object {
        const val FIRST_PAGE = 1
        const val MAX_PAGE_SIZE = 100
    }
}
