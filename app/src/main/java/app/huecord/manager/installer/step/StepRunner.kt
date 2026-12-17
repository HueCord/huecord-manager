package app.huecord.manager.installer.step

import android.os.Build
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.huecord.manager.BuildConfig
import app.huecord.manager.domain.manager.PathManager
import app.huecord.manager.domain.manager.PreferenceManager
import app.huecord.manager.installer.step.download.DownloadBaseStep
import app.huecord.manager.installer.step.download.DownloadLangStep
import app.huecord.manager.installer.step.download.DownloadLibsStep
import app.huecord.manager.installer.step.download.DownloadModStep
import app.huecord.manager.installer.step.download.DownloadResourcesStep
import app.huecord.manager.installer.step.installing.InstallStep
import app.huecord.manager.installer.step.patching.PatchStep
import app.huecord.manager.installer.util.LogEntry
import app.huecord.manager.installer.util.Logger
import app.huecord.manager.utils.DiscordVersion
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

@Stable
class StepRunner(private val discordVersion: DiscordVersion) : KoinComponent {

    private val preferenceManager: PreferenceManager by inject()
    private val paths: PathManager by inject()
    private val debugInfo = """
            ${BuildConfig.MOD_NAME} Manager v${BuildConfig.VERSION_NAME}
            Compilado a partir do commit ${BuildConfig.GIT_COMMIT} em ${BuildConfig.GIT_BRANCH} ${if (BuildConfig.GIT_LOCAL_CHANGES || BuildConfig.GIT_LOCAL_COMMITS) "(com alterações)" else ""}
            
            Executando Android ${Build.VERSION.RELEASE}, nível de API ${Build.VERSION.SDK_INT}
            ABIs compatíveis: ${Build.SUPPORTED_ABIS.joinToString()}
            Dispositivo: ${Build.MANUFACTURER} - ${Build.MODEL} (${Build.DEVICE})
            ${if (Build.VERSION.SDK_INT > Build.VERSION_CODES.S) "SOC: ${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}\n" else "\n\n"} 
            Adicionando o ${BuildConfig.MOD_NAME} ao Discord v$discordVersion
            
            
    """.trimIndent()

    val logger = Logger("StepRunner").also { logger ->
        debugInfo.split("\n").forEach {
            logger.logs += LogEntry(it, LogEntry.Level.INFO)
        }
    }

    private val discordDir = paths.discordDownloads(discordVersion.toVersionCode())

    private val patchedDir = paths.patchedDir.also { it.deleteRecursively() }

    private val signedDir = paths.signedDir.also { it.deleteRecursively() }

    var currentStep by mutableStateOf<Step?>(null)
        private set

    var completed by mutableStateOf<Boolean>(false)
        private set

    var downloadErrored by mutableStateOf<Boolean>(false)

    val steps: ImmutableList<Step> = buildList {
        add(DownloadBaseStep(discordDir, patchedDir, discordVersion.toVersionCode()))
        add(DownloadLibsStep(discordDir, patchedDir, discordVersion.toVersionCode()))
        add(DownloadLangStep(discordDir, patchedDir, discordVersion.toVersionCode()))
        add(DownloadResourcesStep(discordDir, patchedDir, discordVersion.toVersionCode()))
        add(DownloadModStep(patchedDir))

        add(PatchStep(signedDir))

        add(InstallStep(signedDir))
    }.toImmutableList()

    inline fun <reified T : Step> getCompletedStep(): T {
        val step = steps.asSequence()
            .filterIsInstance<T>()
            .filter { it.status == StepStatus.SUCCESSFUL }
            .firstOrNull()

        if (step == null) {
            throw IllegalArgumentException("Nenhuma etapa ${T::class.simpleName} concluída foi encontrada")
        }

        return step
    }

    suspend fun runAll(): Throwable? {
        for ((index, step) in steps.withIndex()) {
            if (completed) return null

            currentStep = step
            val error = step.runCatching(this)
            if (error != null) {
                logger.e("Falha em ${step::class.simpleName}", error)

                completed = true
                return error
            }

            val groupEnds = steps.getOrNull(index + 1)?.group != step.group
            if (groupEnds && !preferenceManager.isDeveloper) {
                val groupMs = steps.filter { it.group == step.group }.sumOf { it.durationMs }
                if (groupMs < 1000) delay(1000L - groupMs)
            }
        }

        completed = true
        return null
    }
}
