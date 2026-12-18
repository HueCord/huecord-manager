package app.huecord.manager.installer.step.installing

import android.content.Context
import app.huecord.manager.R
import app.huecord.manager.domain.manager.InstallManager
import app.huecord.manager.domain.manager.InstallMethod
import app.huecord.manager.domain.manager.PreferenceManager
import app.huecord.manager.installer.InstallOutcome
import app.huecord.manager.installer.Installer
import app.huecord.manager.installer.apksIn
import app.huecord.manager.installer.session.SessionInstaller
import app.huecord.manager.installer.shizuku.ShizukuInstaller
import app.huecord.manager.installer.shizuku.ShizukuPermissions
import app.huecord.manager.installer.step.Step
import app.huecord.manager.installer.step.StepGroup
import app.huecord.manager.installer.step.StepRunner
import app.huecord.manager.utils.isMiui
import app.huecord.manager.utils.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.inject
import java.io.File

class InstallStep(private val apksDir: File) : Step() {

    private val preferences: PreferenceManager by inject()
    private val context: Context by inject()
    private val installManager: InstallManager by inject()

    override val group = StepGroup.INSTALLING
    override val nameRes = R.string.step_installing

    override suspend fun run(runner: StepRunner) {
        runner.logger.i("Instalando os APKs")
        val files = apksIn(apksDir).takeIf { it.isNotEmpty() }
            ?: error("Faltam os APKs da etapa de patches; provavelmente houve uma falha")

        val installMethod = if (preferences.installMethod == InstallMethod.SHIZUKU &&
            !ShizukuPermissions.waitShizukuPermissions()
        ) {
            withContext(Dispatchers.Main) {
                context.applicationContext.showToast(R.string.msg_shizuku_denied)
            }
            InstallMethod.DEFAULT
        } else {
            preferences.installMethod
        }

        val installer: Installer = when (installMethod) {
            InstallMethod.DEFAULT -> SessionInstaller(context)
            InstallMethod.SHIZUKU -> ShizukuInstaller(context)
        }

        when (val outcome = installer.installApks(silent = !isMiui, *files.toTypedArray())) {
            InstallOutcome.Success -> {
                runner.logger.i("HueCord instalado")
                installManager.getInstalled()
            }

            InstallOutcome.Aborted -> error(context.getString(R.string.installer_aborted))

            is InstallOutcome.Failure -> {
                val message = context.getString(outcome.messageRes)
                outcome.detail?.let { runner.logger.e("Detalhe do Android: $it") }
                withContext(Dispatchers.Main) { context.showToast(outcome.messageRes, short = false) }
                error(message)
            }
        }
    }
}
