package app.huecord.manager.installer.step.patching

import app.huecord.manager.BuildConfig
import app.huecord.manager.R
import app.huecord.manager.domain.manager.BundleManager
import app.huecord.manager.domain.manager.PreferenceManager
import app.huecord.manager.installer.step.Step
import app.huecord.manager.installer.step.StepGroup
import app.huecord.manager.installer.step.StepRunner
import app.huecord.manager.installer.step.download.DownloadBaseStep
import app.huecord.manager.installer.step.download.DownloadLangStep
import app.huecord.manager.installer.step.download.DownloadLibsStep
import app.huecord.manager.installer.step.download.DownloadModStep
import app.huecord.manager.installer.step.download.DownloadResourcesStep
import app.huecord.manager.installer.util.Logger
import app.huecord.manager.installer.util.Signer
import app.huecord.manager.utils.deviceAbis
import app.reseam.sdk.LogLevel
import app.reseam.sdk.OptionValue
import app.reseam.sdk.PatchOutput
import app.reseam.sdk.PatchRequest
import app.reseam.sdk.PatchSelection
import app.reseam.sdk.PatchStatus
import app.reseam.sdk.RunEvent
import app.reseam.sdk.Trust
import app.reseam.sdk.patch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.inject
import java.io.File

class PatchStep(private val outputDir: File) : Step() {

    private val preferences: PreferenceManager by inject()
    private val bundleManager: BundleManager by inject()

    override val group = StepGroup.PATCHING
    override val nameRes = R.string.step_patch

    override suspend fun run(runner: StepRunner) {
        val baseApk = runner.getCompletedStep<DownloadBaseStep>().workingCopy
        val libsApk = runner.getCompletedStep<DownloadLibsStep>().workingCopy
        val langApk = runner.getCompletedStep<DownloadLangStep>().workingCopy
        val resApk = runner.getCompletedStep<DownloadResourcesStep>().workingCopy
        val module = runner.getCompletedStep<DownloadModStep>().workingCopy

        val bundle = bundleManager.load()
        if (bundle.custom) {
            runner.logger.w("Usando o pacote de patches personalizado ${bundle.file}, assinado por ${bundle.signer}")
        }

        val request = PatchRequest(
            apkPath = baseApk.absolutePath,
            splitPaths = listOf(libsApk, langApk, resApk).map { it.absolutePath },
            bundlePaths = listOf(bundle.file.absolutePath),
            trust = Trust(keys = listOf(bundle.signer)),
            selection = selection(module),
            output = PatchOutput.SplitDir(outputDir.absolutePath),
            deviceAbis = deviceAbis(),
            signing = Signer.identity,
        )

        val outcome = withContext(Dispatchers.IO) {
            patch(request) { event -> runner.logger.log(event) }
        }
        val metrics = outcome.metrics
        runner.logger.i(
            "Patches aplicados em ${metrics.totalDurationMs} ms" +
                (metrics.peakRssBytes?.let { ", pico de memória de ${it / 1_048_576u} MB" } ?: ""),
        )
    }

    private fun selection(module: File) = PatchSelection(
        enable = listOfNotNull(DEBUGGABLE.takeIf { preferences.debuggable }),
        disable = disabledIcons(preferences.patchIcon),
        options = mapOf(
            HUECORD to mapOf("module" to OptionValue.Path(module.absolutePath)),
            PACKAGE_NAME to mapOf(
                "packageName" to
                    OptionValue.Text(preferences.packageName.ifBlank { BuildConfig.MODDED_APP_PACKAGE_NAME }),
            ),
            APP_NAME to mapOf(
                "appName" to OptionValue.Text(preferences.appName.ifBlank { PreferenceManager.DEFAULT_APP_NAME }),
            ),
        ),
    )

    private fun Logger.log(event: RunEvent) = when (event) {
        is RunEvent.Info -> i(event.message)

        is RunEvent.PhaseStarted -> d("Fase ${event.phase.name.lowercase()}")

        is RunEvent.PatchStarted -> d("Aplicando ${event.patch}")

        is RunEvent.PatchLog -> when (event.field0.level) {
            LogLevel.DEBUG -> d(event.field0.message)
            LogLevel.INFO -> i(event.field0.message)
            LogLevel.WARN -> w(event.field0.message)
        }

        is RunEvent.PatchFinished -> when (val status = event.status) {
            is PatchStatus.Failed -> e("${event.patch} falhou: ${status.reason}")
            is PatchStatus.Skipped -> i("${event.patch} ignorado: ${status.reason}")
            else -> d("${event.patch}: $status")
        }

        is RunEvent.PatchesReverted -> i("Reaplicando ${event.patches.joinToString()}")
    }

    internal companion object {
        private const val PATCHES = "app.huecord.patches.discord"
        const val HUECORD = "$PATCHES.huecord"
        const val PACKAGE_NAME = "$PATCHES.changePackageName"
        const val APP_NAME = "$PATCHES.changeAppName"
        const val DEBUGGABLE = "$PATCHES.enableDebugging"
        const val ICON = "$PATCHES.huecordIcon"
        const val DISCORD_ICON = "$PATCHES.discordIcon"

        fun disabledIcons(patchIcon: Boolean) = listOf(if (patchIcon) DISCORD_ICON else ICON)
    }
}
