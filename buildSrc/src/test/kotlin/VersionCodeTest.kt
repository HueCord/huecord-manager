import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionCodeTest {
    @Test
    fun first() = assertEquals(10000, versionCodeOf("1.0.0"))

    @Test
    fun twoDigitMinor() = assertEquals(11000, versionCodeOf("1.10.0"))

    @Test
    fun major() = assertEquals(20000, versionCodeOf("2.0.0"))

    @Test
    fun ordered() = assertTrue(versionCodeOf("1.10.0") < versionCodeOf("2.0.0"))

    @Test
    fun prefixAndSuffix() = assertEquals(10203, versionCodeOf("v1.2.3-beta"))

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOutOfRange() {
        versionCodeOf("1.100.0")
    }
}
