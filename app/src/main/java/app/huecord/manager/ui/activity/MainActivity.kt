package app.huecord.manager.ui.activity

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.ActivityCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import app.huecord.manager.R
import app.huecord.manager.domain.manager.LanguageManager
import app.huecord.manager.installer.InstallPrompts
import app.huecord.manager.ui.screen.home.HomeScreen
import app.huecord.manager.ui.screen.installer.InstallerScreen
import app.huecord.manager.ui.theme.HueCordManagerTheme
import app.huecord.manager.utils.DiscordVersion
import app.huecord.manager.utils.Intents
import app.huecord.manager.utils.showToast
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.transitions.SlideTransition
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get

class MainActivity : ComponentActivity() {

    private var navigator: Navigator? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        get<LanguageManager>().activityOverride()?.let(::applyOverrideConfiguration)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        }

        val screens = listOfNotNull(HomeScreen(), installScreenOf(intent))

        setContent {
            HueCordManagerTheme {
                Navigator(screens) {
                    navigator = it
                    SlideTransition(it)
                }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                InstallPrompts.pending.filterNotNull().collect { openPrompt() }
            }
        }
    }

    override fun onResume() {
        InstallPrompts.onActivityResuming()
        super.onResume()
        InstallPrompts.resumed = true
    }

    override fun onPause() {
        InstallPrompts.resumed = false
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val screen = installScreenOf(intent) ?: return
        val nav = navigator ?: return
        if (nav.lastItem !is InstallerScreen) nav.push(screen)
    }

    private fun openPrompt() {
        val prompt = InstallPrompts.take(this) ?: return
        runCatching { startActivity(prompt) }.onFailure {
            showToast(R.string.install_fail_permission, short = false)
        }
    }

    private fun installScreenOf(intent: Intent?): Screen? {
        if (intent?.action != Intents.Actions.INSTALL) return null
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
        val version = intent.getStringExtra(Intents.Extras.VERSION) ?: return null
        return DiscordVersion.fromVersionCode(version)?.let(::InstallerScreen)
    }
}
