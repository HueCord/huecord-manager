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

    suspend fun download(downloadUrl: String, destination: File, runner: StepRunner): Boolean {
        val fileName = destination.name
        var lastLoggedPercentage = -1
        val logIncrement = 10

        runner.logger.i("Baixando $fileName de $downloadUrl")

        val result = downloadManager.download(downloadUrl, destination) { newProgress ->
            progress = newProgress

            if (newProgress != null) {
                val currentPercentage = (newProgress * 100f).roundToInt()
                if (currentPercentage > lastLoggedPercentage && (currentPercentage % logIncrement == 0)) {
                    lastLoggedPercentage = currentPercentage
                    runner.logger.d("Progresso do download de $fileName: $currentPercentage%")
                }
            }
        }

        when (result) {
            is DownloadResult.Success -> {
                return true
            }

            is DownloadResult.Error -> {
                runner.logger.e("O servidor atual ${preferenceManager.mirror.name} falhou: ${result.debugReason}")
                return false
            }

            is DownloadResult.Cancelled -> {
                status = StepStatus.UNSUCCESSFUL
                if (destination.delete()) {
                    runner.logger.i("$fileName foi excluído do cache por causa do cancelamento")
                }
                throw CancellationException("Download de $fileName cancelado")
            }
        }
    }

    open suspend fun verify() {
        if (!destination.exists()) {
            error("O arquivo baixado não existe: ${destination.absolutePath}")
        }

        if (destination.length() <= 0) {
            error("O arquivo baixado está vazio: ${destination.absolutePath}")
        }
    }

    override suspend fun run(runner: StepRunner) {
        val fileName = destination.name
        runner.logger.i("Verificando se $fileName está em cache")
        if (destination.exists()) {
            runner.logger.i("Verificando se $fileName não está vazio")
            if (destination.length() > 0) {
                runner.logger.i("$fileName está em cache")
                cached = true

                runner.logger.i("Movendo $fileName para o diretório de trabalho")
                destination.copyTo(workingCopy, true)

                status = StepStatus.SUCCESSFUL
                return
            }

            runner.logger.i("Excluindo o arquivo vazio: $fileName")
            destination.delete()
        }

        runner.logger.i("$fileName não está em cache corretamente, baixando agora")

        var downloadUrl = if (downloadMirrorUrlPath != null) {
            preferenceManager.mirror.baseUrl + downloadMirrorUrlPath
        } else {
            downloadFullUrl
        }

        var successfulDownload = download(downloadUrl!!, destination, runner)

        if (!successfulDownload && downloadMirrorUrlPath != null) {
            for (mirror in Mirror.entries - preferenceManager.mirror) {
                downloadUrl = mirror.baseUrl + downloadMirrorUrlPath
                runner.logger.i("Tentando o servidor: ${mirror.name}")

                if (download(downloadUrl, destination, runner)) {
                    preferenceManager.mirror = mirror
                    successfulDownload = true
                    break
                }
            }
        }

        if (!successfulDownload) {
            mainThread {
                context.showToast(R.string.msg_download_failed)
                runner.downloadErrored = true
            }
            throw Error("Não foi possível baixar $fileName de nenhum servidor.")
        }

        try {
            runner.logger.i("Verificando o arquivo baixado")
            verify()
            runner.logger.i("$fileName baixado com sucesso")
        } catch (t: Throwable) {
            mainThread {
                context.showToast(R.string.msg_download_verify_failed)
            }
            throw t
        }

        runner.logger.i("Movendo $fileName para o diretório de trabalho")
        destination.copyTo(workingCopy, true)
    }
}
