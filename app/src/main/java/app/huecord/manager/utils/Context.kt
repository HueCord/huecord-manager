package app.huecord.manager.utils

import android.content.Context
import android.util.TypedValue
import androidx.annotation.AnyRes
import java.io.InputStream

fun Context.getResBytes(@AnyRes id: Int): ByteArray {
    val tValue = TypedValue()
    this.resources.getValue(
        id,
        tValue,
        true,
    )

    val resPath = tValue.string.toString()

    return this.javaClass.classLoader
        ?.getResourceAsStream(resPath)
        ?.use(InputStream::readBytes)
        ?: error("Não foi possível obter o arquivo de recurso $resPath do APK")
}
