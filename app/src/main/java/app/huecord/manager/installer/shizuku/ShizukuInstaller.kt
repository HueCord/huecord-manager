package app.huecord.manager.installer.shizuku

import android.content.Context
import app.huecord.manager.R
import app.huecord.manager.domain.manager.InstallManager
import app.huecord.manager.installer.Installer
import app.huecord.manager.utils.showToast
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

    override suspend fun installApks(silent: Boolean, vararg apks: File) {
        if (!ShizukuPermissions.waitShizukuPermissions()) {
            withContext(Dispatchers.Main) {
                context.showToast(R.string.msg_shizuku_denied, short = false)
            }

            throw Error("Não foi possível instalar porque faltam as permissões do Shizuku")
        }

        val createResult = executeShellCommand("pm install-create -S ${apks.sumOf { it.length() }}")
        val sessionId = Regex("""\[(\d+)]""").find(createResult)?.groupValues?.get(1)
            ?: throw RuntimeException("Não foi possível criar a sessão de instalação: $createResult")

        apks.forEach {
            executeShellCommand("pm install-write -S ${it.length()} $sessionId ${it.name} -", input = it)
        }

        val commitResult = executeShellCommand("pm install-commit $sessionId")
        if (!commitResult.startsWith("Success") && !commitResult.contains("Completed with warning(s)")) {
            throw RuntimeException("Não foi possível instalar: $commitResult")
        }

        installManager.getInstalled()
    }

    private fun executeShellCommand(command: String, input: File? = null): String {
        @Suppress("DEPRECATION")
        val process = Shizuku.newProcess(arrayOf("sh", "-c", command), null, null)

        process.outputStream.use { stdin -> input?.inputStream()?.use { it.copyTo(stdin) } }

        val errorStr = process.errorStream.bufferedReader().use { it.readText().trim() }
        if (errorStr.isNotBlank()) throw RuntimeException("Não foi possível executar $command:\n\n$errorStr")

        return process.inputStream.bufferedReader().use { it.readText().trim() }
    }
}
