package app.huecord.manager.installer

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.huecord.manager.R

class InstallForegroundService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        val notification = NotificationCompat.Builder(this, InstallPrompts.CHANNEL)
            .setSmallIcon(R.drawable.ic_update)
            .setContentTitle(getString(R.string.install_running_title))
            .setContentText(getString(R.string.install_running_text))
            .setOngoing(true)
            .setSilent(true)
            .setProgress(0, 0, true)
            .setContentIntent(
                launch?.let {
                    PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE)
                },
            )
            .build()

        runCatching {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.Q
                ) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                } else {
                    0
                },
            )
        }.onFailure { stopSelf() }

        if (wakeLock == null) {
            val power = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "HueCordManager:install").apply {
                setReferenceCounted(false)
                acquire(WAKE_LOCK_TIMEOUT)
            }
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val NOTIFICATION_ID = 4202
        private const val WAKE_LOCK_TIMEOUT = 30 * 60 * 1000L

        fun start(context: Context) = runCatching {
            ContextCompat.startForegroundService(context, Intent(context, InstallForegroundService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, InstallForegroundService::class.java))
        }
    }
}
