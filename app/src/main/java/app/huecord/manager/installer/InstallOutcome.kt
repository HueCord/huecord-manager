package app.huecord.manager.installer

import android.content.pm.PackageInstaller
import androidx.annotation.StringRes
import app.huecord.manager.R
import java.io.File

sealed interface InstallOutcome {
    data object Success : InstallOutcome
    data object Aborted : InstallOutcome
    data class Failure(@StringRes val messageRes: Int, val detail: String?) : InstallOutcome
}

private val failureMessages = mapOf(
    PackageInstaller.STATUS_FAILURE_BLOCKED to R.string.install_fail_blocked,
    PackageInstaller.STATUS_FAILURE_INVALID to R.string.install_fail_invalid,
    PackageInstaller.STATUS_FAILURE_CONFLICT to R.string.install_fail_conflict,
    PackageInstaller.STATUS_FAILURE_STORAGE to R.string.install_fail_storage,
    PackageInstaller.STATUS_FAILURE_INCOMPATIBLE to R.string.install_fail_incompatible,
    8 to R.string.install_fail_timeout,
)

fun outcomeOf(status: Int, message: String?): InstallOutcome? = when (status) {
    PackageInstaller.STATUS_PENDING_USER_ACTION -> null
    PackageInstaller.STATUS_SUCCESS -> InstallOutcome.Success
    PackageInstaller.STATUS_FAILURE_ABORTED -> InstallOutcome.Aborted
    else -> InstallOutcome.Failure(failureMessages[status] ?: R.string.install_fail_generic, message)
}

fun apksIn(dir: File): List<File> = dir.listFiles()
    ?.filter { it.isFile && it.extension == "apk" }
    ?.sortedBy { it.name }
    .orEmpty()
