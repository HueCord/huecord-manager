package app.huecord.manager.installer.shizuku

import android.content.Context
import app.huecord.manager.R
import app.huecord.manager.domain.manager.InstallManager
import app.huecord.manager.installer.InstallOutcome
import app.huecord.manager.installer.Installer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import rikka.shizuku.Shizuku
import java.io.File

class ShizukuInstaller(private val context: Context) :
    Installer,
    KoinComponent {

    val installManager: InstallManager by inject()

    override suspend fun installApks(silent: Boolean, vararg apks: File): InstallOutcome = withContext(Dispatchers.IO) {
        if (!ShizukuPermissions.waitShizukuPermissions()) {
            return@withContext InstallOutcome.Failure(R.string.msg_shizuku_denied, null)
        }

        runCatching {
            val createResult = executeShellCommand("pm install-create -S ${apks.sumOf { it.length() }}")
            val sessionId = Regex("""\[(\d+)]""").find(createResult)?.groupValues?.get(1)
                ?: error("Não foi possível criar a sessão de instalação: $createResult")

            runCatching {
                apks.forEach {
                    executeShellCommand("pm install-write -S ${it.length()} $sessionId ${it.name} -", input = it)
                }

                val commitResult = executeShellCommand("pm install-commit $sessionId")
                check(commitResult.startsWith("Success") || commitResult.contains("Completed with warning(s)")) {
                    commitResult
                }
            }.onFailure {
                runCatching { executeShellCommand("pm install-abandon $sessionId") }
            }.getOrThrow()
        }.fold(
            onSuccess = {
                installManager.getInstalled()
                InstallOutcome.Success
            },
            onFailure = { InstallOutcome.Failure(R.string.install_fail_generic, it.message) },
        )
    }

    private fun executeShellCommand(command: String, input: File? = null): String {
        @Suppress("DEPRECATION")
        val process = Shizuku.newProcess(arrayOf("sh", "-c", command), null, null)

        process.outputStream.use { stdin -> input?.inputStream()?.use { it.copyTo(stdin) } }

        val output = process.inputStream.bufferedReader().use { it.readText().trim() }
        val errors = process.errorStream.bufferedReader().use { it.readText().trim() }
        val exit = process.waitFor()
        check(exit == 0) { "Não foi possível executar $command:\n\n${errors.ifBlank { output }}" }

        return output
    }
}
