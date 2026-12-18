package app.huecord.manager.domain.manager

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.huecord.manager.BuildConfig
import app.huecord.manager.R
import app.huecord.manager.installer.session.InstallResultReceiver
import app.huecord.manager.utils.showToast

class InstallManager(private val context: Context, private val prefs: PreferenceManager) {

    var current by mutableStateOf<PackageInfo?>(null)

    init {
        getInstalled()
    }

    fun getInstalled() {
        current = try {
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                    context.packageManager.getPackageInfo(
                        prefs.packageName.ifBlank { BuildConfig.MODDED_APP_PACKAGE_NAME },
                        PackageManager.PackageInfoFlags.of(
                            0L,
                        ),
                    )
                }

                else -> {
                    context.packageManager.getPackageInfo(
                        prefs.packageName.ifBlank { BuildConfig.MODDED_APP_PACKAGE_NAME },
                        0,
                    )
                }
            }
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
    }

    fun launch() {
        getInstalled()
        val intent = current?.let { context.packageManager.getLaunchIntentForPackage(it.packageName) }
        if (intent == null) {
            context.showToast(R.string.msg_launch_failed)
            return
        }
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { context.showToast(R.string.msg_launch_failed) }
    }

    fun uninstall() {
        current?.let {
            context.packageManager.packageInstaller.uninstall(
                it.packageName,
                InstallResultReceiver.callback(context, InstallResultReceiver.ACTION_UNINSTALL, 0).intentSender,
            )
        }
    }
}
