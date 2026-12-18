package app.huecord.manager.installer

import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.ConcurrentHashMap

object InstallResults {

    private val pending = ConcurrentHashMap<Int, CompletableDeferred<InstallOutcome>>()

    fun register(sessionId: Int): CompletableDeferred<InstallOutcome> =
        CompletableDeferred<InstallOutcome>().also { pending[sessionId] = it }

    fun complete(sessionId: Int, outcome: InstallOutcome): Boolean =
        pending.remove(sessionId)?.complete(outcome) ?: false

    fun forget(sessionId: Int) {
        pending.remove(sessionId)
    }
}
