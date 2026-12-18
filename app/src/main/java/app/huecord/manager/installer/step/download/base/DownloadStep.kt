package app.huecord.manager.installer.step.download.base

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.huecord.manager.R
import app.huecord.manager.domain.manager.DownloadManager
import app.huecord.manager.domain.manager.DownloadResult
import app.huecord.manager.domain.manager.Mirror
import app.huecord.manager.domain.manager.PreferenceManager
import app.huecord.manager.installer.step.Step
import app.huecord.manager.installer.step.StepGroup
import app.huecord.manager.installer.step.StepRunner
import app.huecord.manager.installer.step.StepStatus
import app.huecord.manager.utils.isValidApk
import app.huecord.manager.utils.mainThread
import app.huecord.manager.utils.showToast
import kotlinx.coroutines.CancellationException
import org.koin.core.component.inject
import java.io.File
import kotlin.math.roundToInt

@Stable
abstract class DownloadStep : Step() {

    protected val preferenceManager: PreferenceManager by inject()

    private val downloadManager: DownloadManager by inject()
    private val context: Context by inject()

    open val downloadFullUrl: String? = null

    open val downloadMirrorUrlPath: String? = null

    abstract val destination: File

    abstract val workingCopy: File

    override val group: StepGroup = StepGroup.DL

    var cached by mutableStateOf(false)
        private set

    open suspend fun sources(): List<String> {
        val path = downloadMirrorUrlPath ?: return listOfNotNull(downloadFullUrl)
        val preferred = preferenceManager.mirror
        return (listOf(preferred) + (Mirror.entries - preferred)).map { it.baseUrl + path }
    }

    override suspend fun run(runner: StepRunner) {
        val fileName = destination.name
        runner.logger.i("Verificando se $fileName está em cache")
        if (destination.exists()) {
            if (isValidApk(destination)) {
                runner.logger.i("$fileName está em cache")
                cached = true
                runner.logger.i("Movendo $fileName para o diretório de trabalho")
                destination.copyTo(workingCopy, true)
                status = StepStatus.SUCCESSFUL
                return
            }

            runner.logger.w("$fileName em cache está corrompido, baixando de novo")
            destination.delete()
        }

        val urls = sources()
        var lastLoggedPercentage = -1
        runner.logger.i("Baixando $fileName de ${urls.joinToString()}")

        val result = downloadManager.download(urls, destination, ::isValidApk) { newProgress ->
            progress = newProgress
            val percentage = newProgress?.let { (it * 100f).roundToInt() } ?: return@download
            if (percentage > lastLoggedPercentage && percentage % 10 == 0) {
                lastLoggedPercentage = percentage
                runner.logger.d("Progresso do download de $fileName: $percentage%")
            }
        }

        when (result) {
            is DownloadResult.Success -> {
                runner.logger.i("$fileName baixado de ${result.source}")
                Mirror.entries.firstOrNull { result.source.startsWith(it.baseUrl) }
                    ?.let { preferenceManager.mirror = it }
            }

            is DownloadResult.Error -> {
                runner.logger.e("Não foi possível baixar $fileName: ${result.debugReason}")
                mainThread {
                    context.showToast(R.string.msg_download_failed)
                    runner.downloadErrored = true
                }
                error("Não foi possível baixar $fileName. Verifique a internet e tente de novo.")
            }

            DownloadResult.Cancelled -> {
                status = StepStatus.UNSUCCESSFUL
                throw CancellationException("Download de $fileName cancelado")
            }
        }

        runner.logger.i("Movendo $fileName para o diretório de trabalho")
        destination.copyTo(workingCopy, true)
    }
}
