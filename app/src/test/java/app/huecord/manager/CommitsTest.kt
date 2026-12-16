package app.huecord.manager

import app.huecord.manager.network.dto.Commit
import app.huecord.manager.network.utils.FORK_POINT
import app.huecord.manager.network.utils.untilForkPoint
import kotlinx.datetime.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class CommitsTest {
    private fun commit(sha: String) =
        Commit(sha, Commit.Info("m", Commit.Committer(Instant.fromEpochSeconds(0))), "u", null)

    @Test
    fun stopsAtForkPoint() {
        val (kept, reached) = listOf(commit("a"), commit(FORK_POINT), commit("b")).untilForkPoint()
        assertEquals(listOf("a"), kept.map { it.sha })
        assertEquals(true, reached)
    }

    @Test
    fun keepsPageWithoutForkPoint() {
        val (kept, reached) = listOf(commit("a"), commit("b")).untilForkPoint()
        assertEquals(listOf("a", "b"), kept.map { it.sha })
        assertEquals(false, reached)
    }

    @Test
    fun forkPointIsHueCordUpstreamBase() = assertEquals("9ca0d587c8b5a7efce554276d2a213eb84976c29", FORK_POINT)
}
