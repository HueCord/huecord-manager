package app.huecord.manager.utils

import android.os.Build
import app.reseam.sdk.Abi

fun abiOf(name: String): Abi? = Abi.entries.firstOrNull { it.name == name.uppercase().replace('-', '_') }

fun deviceAbis(): List<Abi> = Build.SUPPORTED_ABIS.mapNotNull(::abiOf)
