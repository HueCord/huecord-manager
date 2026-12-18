package app.huecord.manager.installer.util

import android.util.Log
import androidx.compose.runtime.Stable
import java.util.concurrent.CopyOnWriteArrayList

@Stable
class Logger(private val tag: String) {

    val logs: MutableList<LogEntry> = CopyOnWriteArrayList()

    fun d(msg: String?) {
        log(msg, LogEntry.Level.DEBUG)
        Log.d(tag, msg.toString())
    }

    fun i(msg: String?) {
        log(msg, LogEntry.Level.INFO)
        Log.i(tag, msg.toString())
    }

    fun e(msg: String?) {
        log(msg, LogEntry.Level.ERROR)
        Log.e(tag, msg.toString())
    }

    fun w(msg: String?) {
        log(msg, LogEntry.Level.INFO)
        Log.w(tag, msg.toString())
    }

    fun e(msg: String?, th: Throwable?) {
        newline()
        e(msg)
        if (th != null) e(th.stackTraceToString().trim())
    }

    private fun log(msg: String?, level: LogEntry.Level) {
        msg?.let {
            msg.split("\n").forEach {
                logs += LogEntry(it, level)
            }
        }
    }

    private fun newline() {
        i("\n")
    }
}
