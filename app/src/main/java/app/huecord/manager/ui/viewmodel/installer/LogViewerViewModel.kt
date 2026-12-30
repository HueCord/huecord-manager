package app.huecord.manager.ui.viewmodel.installer

import android.content.Context
import android.content.Intent
import androidx.core.app.ShareCompat
import androidx.core.content.FileProvider
import app.huecord.manager.BuildConfig
import app.huecord.manager.R
import app.huecord.manager.installer.util.LogEntry
import app.huecord.manager.utils.copyText
import app.huecord.manager.utils.showToast
import cafe.adriel.voyager.core.model.ScreenModel
import java.io.File

class LogViewerViewModel(private val context: Context, val logs: List<LogEntry>) : ScreenModel {

    private val tempLogStorageDir = context.filesDir.resolve("logsTmp").also {
        it.mkdirs()
    }

    val logsString by lazy {
        logs.joinToString("\n") { it.toString() }
    }

    val maxLogLength = logs.maxOf { it.message.length }

    fun copyLog(log: LogEntry) {
        context.copyText(log.toString())
        context.showToast(R.string.msg_copied)
    }

    fun copyLogs() {
        context.copyText(logsString)
        context.showToast(R.string.msg_copied)
    }

    private fun saveToAppStorage(): File {
        tempLogStorageDir.deleteRecursively()
        tempLogStorageDir.mkdirs()

        val tmpFile = tempLogStorageDir.resolve("${BuildConfig.MOD_NAME}-Manager-${System.currentTimeMillis()}.log")
        tmpFile.outputStream().use { stream ->
            stream.write(logsString.toByteArray())
        }

        return tmpFile
    }

    fun shareLogs(activityContext: Context) {
        val saved = runCatching { saveToAppStorage() }.getOrElse {
            activityContext.showToast(R.string.msg_logs_failed, short = false)
            return
        }
        val uri = FileProvider.getUriForFile(
            activityContext,
            BuildConfig.APPLICATION_ID + ".provider",
            saved,
        )

        ShareCompat.IntentBuilder(activityContext)
            .setType("text/plain")
            .setStream(uri)
            .apply {
                intent.apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            .startChooser()
    }
}
