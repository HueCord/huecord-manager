package app.huecord.manager.ui.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import app.huecord.manager.BuildConfig
import app.huecord.manager.R

@Composable
fun AppIcon(customIcon: Boolean, modifier: Modifier = Modifier) {
    val iconColor = Color(if (customIcon) BuildConfig.MODDED_APP_ICON else BuildConfig.DISCORD_APP_ICON)

    Image(
        painter = painterResource(id = R.drawable.ic_discord_icon),
        contentDescription = null,
        modifier = modifier
            .clip(CircleShape)
            .background(iconColor),
    )
}
