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

class CommitsPagingSource(private val repo: RestRepository) : PagingSource<Int, Commit>() {

    override fun getRefreshKey(state: PagingState<Int, Commit>): Int? = state.anchorPosition?.let {
        state.closestPageToPosition(it)?.prevKey
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Commit> {
        val page = params.key ?: 0

        return when (val response = repo.getCommits(BuildConfig.REPO, page)) {
            is ApiResponse.Success -> {
                val (commits, reachedFork) = response.data.untilForkPoint()
                LoadResult.Page(
                    data = commits,
                    prevKey = if (page > 0) page - 1 else null,
                    nextKey = if (commits.isNotEmpty() && !reachedFork) page + 1 else null,
                )
            }

            is ApiResponse.Failure -> LoadResult.Error(response.error)

            is ApiResponse.Error -> LoadResult.Error(response.error)
        }
    }
}
