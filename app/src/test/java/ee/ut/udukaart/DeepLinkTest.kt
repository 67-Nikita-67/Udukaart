package ee.ut.udukaart

import org.junit.Assert.*
import org.junit.Test

class DeepLinkTest {

    @Test
    fun validPlace() {

        val result = parseDeepLink(
            "udukaart://koht?lat=59.437&lon=24.745"
        )

        assertEquals(
            LinkResult.Accepted(
                LinkDestination.Place(
                    59.437,
                    24.745
                )
            ),
            result
        )
    }

    @Test
    fun placeRoundTrip() {

        val link = placeLink(
            59.437,
            24.745
        )

        assertEquals(
            LinkResult.Accepted(
                LinkDestination.Place(
                    59.437,
                    24.745
                )
            ),
            parseDeepLink(link)
        )
    }

    @Test
    fun districtRoundTrip() {

        val link = districtLink(
            "Tallinn",
            "Põhja-Tallinn"
        )

        assertEquals(
            LinkResult.Accepted(
                LinkDestination.District(
                    "Tallinn",
                    "Põhja-Tallinn"
                )
            ),
            parseDeepLink(link)
        )
    }

    @Test
    fun albumRoundTrip() {

        assertEquals(
            LinkResult.Accepted(
                LinkDestination.Album
            ),
            parseDeepLink(albumLink())
        )
    }

    @Test
    fun mapRoundTrip() {

        assertEquals(
            LinkResult.Accepted(
                LinkDestination.Map
            ),
            parseDeepLink(mapLink())
        )
    }

    @Test
    fun similarSchemeIsRejected() {

        assertEquals(
            LinkResult.Rejected(
                LinkError.WRONG_SCHEME
            ),
            parseDeepLink(
                "udukaartfake://koht?lat=59&lon=24"
            )
        )
    }

    @Test
    fun unknownDestination() {

        assertEquals(
            LinkResult.Rejected(
                LinkError.UNKNOWN_DESTINATION
            ),
            parseDeepLink(
                "udukaart://admin"
            )
        )
    }

    @Test
    fun missingCoordinate() {

        assertEquals(
            LinkResult.Rejected(
                LinkError.MISSING_PARAMETER
            ),
            parseDeepLink(
                "udukaart://koht?lat=59"
            )
        )
    }

    @Test
    fun unknownParameter() {

        assertEquals(
            LinkResult.Rejected(
                LinkError.UNKNOWN_PARAMETER
            ),
            parseDeepLink(
                "udukaart://koht?lat=59&lon=24&admin=true"
            )
        )
    }

    @Test
    fun nonNumericCoordinate() {

        assertEquals(
            LinkResult.Rejected(
                LinkError.INVALID_COORDINATE
            ),
            parseDeepLink(
                "udukaart://koht?lat=abc&lon=24"
            )
        )
    }

    @Test
    fun latitudeOutsideEarth() {

        assertEquals(
            LinkResult.Rejected(
                LinkError.INVALID_COORDINATE
            ),
            parseDeepLink(
                "udukaart://koht?lat=100&lon=24"
            )
        )
    }

    @Test
    fun longitudeOutsideEarth() {

        assertEquals(
            LinkResult.Rejected(
                LinkError.INVALID_COORDINATE
            ),
            parseDeepLink(
                "udukaart://koht?lat=59&lon=200"
            )
        )
    }

    @Test
    fun nanCoordinate() {

        assertEquals(
            LinkResult.Rejected(
                LinkError.INVALID_COORDINATE
            ),
            parseDeepLink(
                "udukaart://koht?lat=NaN&lon=24"
            )
        )
    }

    @Test
    fun duplicateParameter() {

        assertEquals(
            LinkResult.Rejected(
                LinkError.INVALID_PARAMETER
            ),
            parseDeepLink(
                "udukaart://koht?lat=59&lat=60&lon=24"
            )
        )
    }

    @Test
    fun lockedHistory() {

        assertEquals(
            LinkResult.Rejected(
                LinkError.LOCKED_CONTENT
            ),
            parseDeepLink(historyLink())
        )
    }

    @Test
    fun unlockedHistory() {

        assertEquals(
            LinkResult.Accepted(
                LinkDestination.History
            ),
            parseDeepLink(
                historyLink(),
                unlocked = true
            )
        )
    }

    @Test
    fun malformedLink() {

        assertEquals(
            LinkResult.Rejected(
                LinkError.MALFORMED
            ),
            parseDeepLink(
                "udukaart://koht?lat=%ZZ"
            )
        )
    }
}