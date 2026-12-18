package app.huecord.manager.installer

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.huecord.manager.BuildConfig
import app.huecord.manager.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object InstallPrompts {

    const val CHANNEL = "${BuildConfig.APPLICATION_ID}.notifications.INSTALL"
    private const val NOTIFICATION_ID = 4201

    private val current = MutableStateFlow<Intent?>(null)
    val pending: StateFlow<Intent?> = current.asStateFlow()

    @Volatile
    var resumed = false

    fun show(context: Context, intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        current.value = intent
        if (!resumed) notify(context)
    }

    fun take(context: Context): Intent? {
        val intent = current.value ?: return null
        current.value = null
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        return intent
    }

    private fun notify(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!manager.areNotificationsEnabled()) return

        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            ?: return
        val tap = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launch,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_update)
            .setContentTitle(context.getString(R.string.install_prompt_title))
            .setContentText(context.getString(R.string.install_prompt_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(tap)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }
}
