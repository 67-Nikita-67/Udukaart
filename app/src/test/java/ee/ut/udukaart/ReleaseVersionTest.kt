package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class ReleaseVersionTest {

    @Test
    fun finalVersionHasCorrectCode() {

        assertEquals(
            1000099,
            versionCodeOf("1.0.0")
        )
    }

    @Test
    fun releaseCandidateComesBeforeFinal() {

        assertTrue(

            versionCodeOf("1.5.0-rc1") <
                    versionCodeOf("1.5.0")
        )
    }

    @Test
    fun releaseCandidatesAreOrdered() {

        assertTrue(

            versionCodeOf("1.5.0-rc2") <
                    versionCodeOf("1.5.0-rc10")
        )
    }

    @Test
    fun patchVersionIncreasesCode() {

        assertTrue(

            versionCodeOf("1.0.0") <
                    versionCodeOf("1.0.1")
        )
    }

    @Test
    fun minorVersionIncreasesCode() {

        assertTrue(

            versionCodeOf("1.0.99") <
                    versionCodeOf("1.1.0")
        )
    }

    @Test
    fun majorVersionIncreasesCode() {

        assertTrue(

            versionCodeOf("1.99.99") <
                    versionCodeOf("2.0.0")
        )
    }

    @Test(
        expected = IllegalArgumentException::class
    )
    fun invalidVersionIsRejected() {

        versionCodeOf("1.5")
    }

    @Test(
        expected = IllegalArgumentException::class
    )
    fun invalidCandidateIsRejected() {

        versionCodeOf("1.5.0-rc99")
    }
}