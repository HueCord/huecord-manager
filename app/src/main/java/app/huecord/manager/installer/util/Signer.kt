package app.huecord.manager.installer.util

import android.content.Context
import app.reseam.sdk.SigningIdentity
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

object Signer : KoinComponent {
    private val context by inject<Context>()

    val identity: SigningIdentity by lazy {
        SigningIdentity.Files(
            key = context.filesDir.resolve("signing.pk8").absolutePath,
            cert = context.filesDir.resolve("signing.der").absolutePath,
        )
    }
}
