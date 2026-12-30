package app.huecord.manager.ui.viewmodel.installer

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.ShareCompat
import androidx.core.content.FileProvider
import app.huecord.manager.BuildConfig
import app.huecord.manager.R
import app.huecord.manager.domain.manager.InstallManager
import app.huecord.manager.domain.manager.PathManager
import app.huecord.manager.installer.InstallForegroundService
import app.huecord.manager.installer.step.Step
import app.huecord.manager.installer.step.StepGroup
import app.huecord.manager.installer.step.StepRunner
import app.huecord.manager.utils.DiscordVersion
import app.huecord.manager.utils.showToast
import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

class InstallerViewModel(
    private val context: Context,
    private val installManager: InstallManager,
    private val paths: PathManager,
    discordVersion: DiscordVersion,
) : ScreenModel {

    val runner = StepRunner(discordVersion)

    val groupedSteps: ImmutableMap<StepGroup, List<Step>> = StepGroup.entries
        .associateWith { group ->
            runner.steps.filter { step -> step.group == group }
        }
        .toImmutableMap()

    private val tempLogStorageDir = context.filesDir.resolve("logsTmp").also {
        it.mkdirs()
    }

    private val logsString by lazy {
        runner.logger.logs.joinToString("\n") { it.toString() }
    }

    private val installationRunning = AtomicBoolean(false)

    private val job = screenModelScope.launch(Dispatchers.Main) {
        if (installationRunning.getAndSet(true)) {
            return@launch
        }

        InstallForegroundService.start(context)
        try {
            withContext(Dispatchers.IO) {
                runner.runAll()
            }
        } finally {
            InstallForegroundService.stop(context)
        }
    }

    var backDialogOpened by mutableStateOf(false)
        private set

    var expandedGroup by mutableStateOf<StepGroup?>(null)
        private set

    fun logError(msg: String?) {
        runner.logger.e("")
        runner.logger.e(msg)
    }

    fun clearCache() {
        paths.clearCache()
        context.showToast(R.string.msg_cleared_cache)
    }

    fun openBackDialog() {
        backDialogOpened = true
    }

    fun closeBackDialog() {
        backDialogOpened = false
    }

    fun dismissDownloadFailedDialog() {
        runner.downloadErrored = false
    }

    fun expandGroup(group: StepGroup?) {
        expandedGroup = group
    }

    fun launchMod() {
        installManager.launch()
    }

    fun cancelInstall() {
        runCatching {
            job.cancel("O usuário saiu do instalador")
        }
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
