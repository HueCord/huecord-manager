package app.huecord.manager

import app.huecord.manager.utils.abiOf
import app.reseam.sdk.Abi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AbiTest {
    @Test
    fun arm64() = assertEquals(Abi.ARM64_V8A, abiOf("arm64-v8a"))

    @Test
    fun armeabiV7a() = assertEquals(Abi.ARMEABI_V7A, abiOf("armeabi-v7a"))

    @Test
    fun x86_64() = assertEquals(Abi.X86_64, abiOf("x86_64"))

    @Test
    fun unknownAbiIsSkipped() = assertNull(abiOf("loongarch64"))
}
