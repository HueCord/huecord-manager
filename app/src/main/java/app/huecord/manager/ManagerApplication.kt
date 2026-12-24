package app.huecord.manager

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.res.Configuration
import android.system.Os
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import app.huecord.manager.di.httpModule
import app.huecord.manager.di.managerModule
import app.huecord.manager.di.repositoryModule
import app.huecord.manager.di.viewModelModule
import app.huecord.manager.domain.manager.LanguageManager
import app.huecord.manager.domain.manager.PreferenceManager
import app.huecord.manager.domain.manager.UpdateCheckerDuration
import app.huecord.manager.installer.InstallPrompts
import app.huecord.manager.updatechecker.worker.UpdateWorker
import app.reseam.sdk.ReseamAndroidHost
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class ManagerApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        Os.setenv("TMPDIR", cacheDir.absolutePath, false)
        ReseamAndroidHost.setClassLoader(classLoader)

        startKoin {
            androidContext(this@ManagerApplication)
            modules(
                httpModule,
                managerModule,
                viewModelModule,
                repositoryModule,
            )
        }

        get<LanguageManager>().restore()
        initNotificationChannels()

        val prefs: PreferenceManager = get()

        if (prefs.updateDuration != UpdateCheckerDuration.DISABLED) {
            val duration = prefs.updateDuration
            WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
                "app.huecord.manager.UPDATE_CHECK",
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<UpdateWorker>(duration.time, duration.unit)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build(),
            )
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        get<LanguageManager>().restore()
        initNotificationChannels()
    }

    private fun initNotificationChannels() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val updates = NotificationChannel(
            "${BuildConfig.APPLICATION_ID}.notifications.UPDATE",
            getString(R.string.update_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        )

        val install = NotificationChannel(
            InstallPrompts.CHANNEL,
            getString(R.string.install_channel),
            NotificationManager.IMPORTANCE_HIGH,
        )

        nm.createNotificationChannels(listOf(updates, install))
    }
}
