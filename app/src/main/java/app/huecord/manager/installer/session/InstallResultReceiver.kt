package app.huecord.manager.installer.session

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import app.huecord.manager.R
import app.huecord.manager.domain.manager.InstallManager
import app.huecord.manager.installer.InstallOutcome
import app.huecord.manager.installer.InstallPrompts
import app.huecord.manager.installer.InstallResults
import app.huecord.manager.installer.outcomeOf
import app.huecord.manager.utils.showToast
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class InstallResultReceiver :
    BroadcastReceiver(),
    KoinComponent {

    private val installManager: InstallManager by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)

        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            confirmationOf(intent)?.let { InstallPrompts.show(context, it) }
            return
        }

        if (intent.action == ACTION_UNINSTALL) {
            installManager.getInstalled()
            return
        }

        val outcome = outcomeOf(status, message) ?: return
        val sessionId = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        if (!InstallResults.complete(sessionId, outcome)) {
            installManager.getInstalled()
            when (outcome) {
                InstallOutcome.Success -> context.showToast(R.string.installer_success)
                InstallOutcome.Aborted -> context.showToast(R.string.installer_aborted)
                is InstallOutcome.Failure -> context.showToast(outcome.messageRes, short = false)
            }
        }
    }

    private fun confirmationOf(intent: Intent): Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
    } else {
        @Suppress("DEPRECATION")
        intent.getParcelableExtra(Intent.EXTRA_INTENT)
    }

    companion object {
        const val ACTION_INSTALL = "app.huecord.manager.actions.INSTALL_RESULT"
        const val ACTION_UNINSTALL = "app.huecord.manager.actions.UNINSTALL_RESULT"

        fun callback(context: Context, action: String, requestCode: Int) = PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, InstallResultReceiver::class.java).setAction(action).setPackage(context.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0,
        )
    }
}
