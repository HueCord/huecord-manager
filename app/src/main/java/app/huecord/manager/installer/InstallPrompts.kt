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
import java.util.concurrent.atomic.AtomicInteger

object InstallPrompts {

    const val CHANNEL = "${BuildConfig.APPLICATION_ID}.notifications.INSTALL"
    private const val NOTIFICATION_ID = 4201

    private val current = MutableStateFlow<Intent?>(null)
    val pending: StateFlow<Intent?> = current.asStateFlow()

    @Volatile
    var resumed = false

    @Volatile
    private var opened = false

    private val returnCount = AtomicInteger()

    val returns: Int get() = returnCount.get()

    fun onActivityResuming() {
        if (opened) {
            opened = false
            returnCount.incrementAndGet()
        }
    }

    fun clear(context: Context) {
        current.value = null
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    fun show(context: Context, intent: Intent) {
        current.value = intent
        if (!resumed) notify(context)
    }

    fun take(context: Context): Intent? {
        val intent = current.value ?: return null
        clear(context)
        opened = true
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
