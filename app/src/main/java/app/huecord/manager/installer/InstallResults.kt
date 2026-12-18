package app.huecord.manager.installer

import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.ConcurrentHashMap

object InstallResults {

    private val pending = ConcurrentHashMap<Int, CompletableDeferred<InstallOutcome>>()
    private val abandoned = ConcurrentHashMap.newKeySet<Int>()

    fun register(sessionId: Int): CompletableDeferred<InstallOutcome> =
        CompletableDeferred<InstallOutcome>().also { pending[sessionId] = it }

    fun isPending(sessionId: Int) = pending.containsKey(sessionId)

    fun complete(sessionId: Int, outcome: InstallOutcome): Boolean {
        if (abandoned.remove(sessionId)) return true
        return pending.remove(sessionId)?.complete(outcome) ?: false
    }

    fun forget(sessionId: Int) {
        if (pending.remove(sessionId)?.isActive == true) abandoned += sessionId
    }
}
