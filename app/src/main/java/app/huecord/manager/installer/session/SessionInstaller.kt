package app.huecord.manager.installer.session

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageInstaller.SessionParams
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import app.huecord.manager.R
import app.huecord.manager.installer.InstallOutcome
import app.huecord.manager.installer.InstallPrompts
import app.huecord.manager.installer.InstallResults
import app.huecord.manager.installer.Installer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

internal class SessionInstaller(private val context: Context) : Installer {

    private val packageManager: PackageManager = context.packageManager
    private val packageInstaller: PackageInstaller = packageManager.packageInstaller

    override suspend fun installApks(silent: Boolean, vararg apks: File): InstallOutcome = withContext(Dispatchers.IO) {
        if (!awaitInstallPermission()) {
            return@withContext InstallOutcome.Failure(R.string.install_fail_permission, null)
        }

        val params = SessionParams(SessionParams.MODE_FULL_INSTALL).apply {
            setSize(apks.sumOf { it.length() })
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setInstallScenario(PackageManager.INSTALL_SCENARIO_FAST)
                if (silent) setRequireUserAction(SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }

        abandonLeftovers()
        val sessionId = packageInstaller.createSession(params)
        val result = InstallResults.register(sessionId)

        try {
            packageInstaller.openSession(sessionId).use { session ->
                for (apk in apks) {
                    apk.inputStream().use { input ->
                        session.openWrite(apk.name, 0, apk.length()).use { output ->
                            input.copyTo(output, BUFFER_SIZE)
                            session.fsync(output)
                        }
                    }
                }
                val callback = InstallResultReceiver.callback(context, InstallResultReceiver.ACTION_INSTALL, sessionId)
                session.commit(callback.intentSender)
            }
        } catch (e: Throwable) {
            InstallResults.forget(sessionId)
            runCatching { packageInstaller.abandonSession(sessionId) }
            if (e is CancellationException) throw e
            return@withContext InstallOutcome.Failure(R.string.install_fail_generic, e.message ?: e::class.simpleName)
        }

        try {
            withTimeoutOrNull(RESULT_TIMEOUT) { result.await() }
                ?: InstallOutcome.Failure(R.string.install_fail_no_response, null)
        } finally {
            InstallResults.forget(sessionId)
            InstallPrompts.clear(context)
            withContext(NonCancellable) {
                runCatching {
                    packageInstaller.getSessionInfo(sessionId)?.let { packageInstaller.abandonSession(sessionId) }
                }
            }
        }
    }

    private fun abandonLeftovers() {
        packageInstaller.mySessions
            .filter { !InstallResults.isPending(it.sessionId) }
            .forEach { runCatching { packageInstaller.abandonSession(it.sessionId) } }
    }

    private suspend fun awaitInstallPermission(): Boolean {
        if (packageManager.canRequestPackageInstalls()) return true

        val before = InstallPrompts.returns
        InstallPrompts.show(
            context,
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")),
        )
        val granted = withTimeoutOrNull(PERMISSION_TIMEOUT) {
            while (!packageManager.canRequestPackageInstalls()) {
                if (InstallPrompts.returns > before) {
                    delay(RETURN_GRACE)
                    return@withTimeoutOrNull packageManager.canRequestPackageInstalls()
                }
                delay(300)
            }
            true
        } ?: false
        if (!granted) InstallPrompts.clear(context)
        return granted
    }

    private companion object {
        const val BUFFER_SIZE = 1024 * 1024
        const val RESULT_TIMEOUT = 10 * 60 * 1000L
        const val PERMISSION_TIMEOUT = 3 * 60 * 1000L
        const val RETURN_GRACE = 1500L
    }
}
