package app.huecord.manager.utils

import androidx.annotation.StringRes
import app.huecord.manager.BuildConfig
import app.huecord.manager.R

object Constants {
    val TEAM_MEMBERS = listOf(
        TeamMember("DarkModeBR", R.string.role_lead, "DarkModeBR"),
    )

    val DUMMY_VERSION = DiscordVersion(1, 0, DiscordVersion.Type.STABLE)
}

object Intents {

    object Actions {
        const val INSTALL = "${BuildConfig.APPLICATION_ID}.intents.actions.INSTALL"
    }

    object Extras {
        const val VERSION = "${BuildConfig.APPLICATION_ID}.intents.extras.VERSION"
    }
}

object Channels {
    const val UPDATE = "${BuildConfig.APPLICATION_ID}.notifications.UPDATE"
}

data class TeamMember(
    val name: String,
    @StringRes val roleRes: Int,
    val username: String = name,
    val project: String = "",
)
